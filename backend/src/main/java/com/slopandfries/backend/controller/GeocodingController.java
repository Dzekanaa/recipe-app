package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.GeocodingResultDto;
import com.slopandfries.backend.service.GeocodingService;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

//   GET /api/geocoding/search?country=&region=&city=   up to 5 places (signed in)
// Signed in only, so the public cannot use our server to flood Nominatim.
@RestController
@RequiredArgsConstructor
public class GeocodingController {

    private final GeocodingService geocoding;

    @GetMapping("/api/geocoding/search")
    public List<GeocodingResultDto> search(@RequestParam(required = false) String country,
                                           @RequestParam(required = false) String region,
                                           @RequestParam(required = false) String city) {
        if (Stream.of(country, region, city).allMatch(v -> v == null || v.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a country, region or city first.");
        }
        return geocoding.search(country, region, city);
    }
}
