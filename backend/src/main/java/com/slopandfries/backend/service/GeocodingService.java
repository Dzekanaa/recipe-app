package com.slopandfries.backend.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.slopandfries.backend.dto.GeocodingResultDto;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

// Finds coordinates for a recipe origin with Nominatim (OpenStreetMap).
//
// Nominatim usage policy (https://operations.osmfoundation.org/policies/nominatim/):
//  - at most 1 request per second   -> throttle()
//  - an identifying User-Agent      -> app.geocoding.user-agent
//  - cache results                  -> cache
// That is why the browser does not call Nominatim directly: it goes through GET /api/geocoding/search.
@Service
public class GeocodingService {

    private static final Logger log = LoggerFactory.getLogger(GeocodingService.class);
    private static final long MIN_INTERVAL_MS = 1100;
    private static final int MAX_RESULTS = 5;
    private static final int MAX_CACHE_SIZE = 1000;

    private final RestClient client;
    private final String baseUrl;
    private final Map<String, List<GeocodingResultDto>> cache = new ConcurrentHashMap<>();
    private long lastRequestAt = 0;

    public GeocodingService(
            @Value("${app.geocoding.url:https://nominatim.openstreetmap.org}") String baseUrl,
            @Value("${app.geocoding.user-agent:SlopAndFries/1.0 (student project)}") String userAgent) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.baseUrl = baseUrl;
        this.client = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .defaultHeader(HttpHeaders.ACCEPT_LANGUAGE, "en")
                .build();
    }

    // Up to 5 places. Throws 503 if Nominatim cannot be reached.
    public List<GeocodingResultDto> search(String country, String region, String city) {
        country = clean(country);
        region = clean(region);
        city = clean(city);
        if (country == null && region == null && city == null) {
            return List.of();
        }
        String key = Stream.of(country, region, city)
                .map(v -> v == null ? "" : v.toLowerCase(Locale.ROOT))
                .reduce((a, b) -> a + "|" + b).orElse("");
        List<GeocodingResultDto> cached = cache.get(key);
        if (cached != null) return cached;

        // structured search is more exact; if it finds nothing, try the names as free text
        List<GeocodingResultDto> results = fetch(structuredQuery(country, region, city));
        if (results.isEmpty()) {
            String text = String.join(", ", Stream.of(city, region, country).filter(v -> v != null).toList());
            results = fetch(Map.of("q", text));
        }
        if (cache.size() >= MAX_CACHE_SIZE) cache.clear();
        cache.put(key, results);
        return results;
    }

    // Best match, or empty if nothing was found or the service is down.
    // Used when saving a recipe: a missing map location must not stop the user from publishing.
    public Optional<GeocodingResultDto> locate(String country, String region, String city) {
        try {
            return search(country, region, city).stream().findFirst();
        } catch (ResponseStatusException e) {
            log.warn("Geocoding failed for {}, {}, {}: {}", country, region, city, e.getReason());
            return Optional.empty();
        }
    }

    // ---------------------------------------------------------------- helpers

    private static Map<String, String> structuredQuery(String country, String region, String city) {
        Map<String, String> params = new LinkedHashMap<>();
        if (country != null) params.put("country", country);
        if (region != null) params.put("state", region);
        if (city != null) params.put("city", city);
        return params;
    }

    private List<GeocodingResultDto> fetch(Map<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl).path("/search")
                .queryParam("format", "jsonv2")
                .queryParam("addressdetails", 1)
                .queryParam("limit", MAX_RESULTS);
        // values go in as URI variables, so "&", "+" etc. in a name are encoded correctly
        params.keySet().forEach(name -> builder.queryParam(name, "{" + name + "}"));
        URI uri = builder.encode().buildAndExpand(params).toUri();

        throttle();
        try {
            NominatimPlace[] places = client.get().uri(uri).retrieve().body(NominatimPlace[].class);
            List<GeocodingResultDto> results = new ArrayList<>();
            if (places != null) {
                for (NominatimPlace place : places) {
                    GeocodingResultDto dto = place.toDto();
                    if (dto != null) results.add(dto);
                }
            }
            return results;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The location service is not available right now. "
                            + "You can still publish the recipe, the location will be looked up later.", e);
        }
    }

    private synchronized void throttle() {
        long wait = lastRequestAt + MIN_INTERVAL_MS - System.currentTimeMillis();
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastRequestAt = System.currentTimeMillis();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim().replaceAll("\\s+", " ");
    }

    // ------------------------------------------------- Nominatim JSON (jsonv2)

    public record NominatimPlace(String lat, String lon, @JsonProperty("display_name") String displayName,
                                 NominatimAddress address) {

        // null if the place has no usable coordinates
        GeocodingResultDto toDto() {
            if (lat == null || lon == null) return null;
            double latitude;
            double longitude;
            try {
                latitude = Double.parseDouble(lat);
                longitude = Double.parseDouble(lon);
            } catch (NumberFormatException e) {
                return null;
            }
            NominatimAddress a = address == null
                    ? new NominatimAddress(null, null, null, null, null, null, null)
                    : address;
            return new GeocodingResultDto(displayName, a.country(), firstOf(a.state(), a.county()),
                    firstOf(a.city(), a.town(), a.village(), a.municipality()), latitude, longitude);
        }

        private static String firstOf(String... values) {
            for (String v : values) {
                if (v != null && !v.isBlank()) return v;
            }
            return null;
        }
    }

    public record NominatimAddress(String country, String state, String county, String city, String town,
                            String village, String municipality) {
    }
}
