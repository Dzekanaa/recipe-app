package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.RegionDto;
import com.slopandfries.backend.model.Region;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Predefined regions a user can choose on the profile (coordinates are needed for the map).
// Extend the list here; the code must stay unique and should never change once used.
public final class RegionCatalog {

    public record Entry(String code, String country, String name, double latitude, double longitude) {

        public Region toRegion() {
            Region region = new Region();
            region.setCountry(country);
            region.setName(name);
            region.setLatitude(latitude);
            region.setLongitude(longitude);
            return region;
        }

        public RegionDto toDto() {
            return new RegionDto(code, country, name, latitude, longitude);
        }
    }

    public static final List<Entry> ALL = List.of(
            new Entry("RS-BG", "Serbia", "Belgrade", 44.8125, 20.4612),
            new Entry("RS-VO", "Serbia", "Vojvodina", 45.2671, 19.8335),
            new Entry("RS-SW", "Serbia", "Sumadija and Western Serbia", 44.0128, 20.9114),
            new Entry("RS-SE", "Serbia", "Southern and Eastern Serbia", 43.3209, 21.8958),
            new Entry("BA", "Bosnia and Herzegovina", "Bosnia and Herzegovina", 43.8563, 18.4131),
            new Entry("BG", "Bulgaria", "Bulgaria", 42.6977, 23.3219),
            new Entry("HR", "Croatia", "Croatia", 45.8150, 15.9819),
            new Entry("FR", "France", "France", 48.8566, 2.3522),
            new Entry("DE", "Germany", "Germany", 52.5200, 13.4050),
            new Entry("GR", "Greece", "Greece", 37.9838, 23.7275),
            new Entry("HU", "Hungary", "Hungary", 47.4979, 19.0402),
            new Entry("IT", "Italy", "Italy", 41.9028, 12.4964),
            new Entry("ME", "Montenegro", "Montenegro", 42.4304, 19.2594),
            new Entry("MK", "North Macedonia", "North Macedonia", 41.9981, 21.4254),
            new Entry("RO", "Romania", "Romania", 44.4268, 26.1025),
            new Entry("SI", "Slovenia", "Slovenia", 46.0569, 14.5058),
            new Entry("ES", "Spain", "Spain", 40.4168, -3.7038),
            new Entry("TR", "Turkey", "Turkey", 39.9334, 32.8597));

    private RegionCatalog() {
    }

    public static Optional<Entry> byCode(String code) {
        return ALL.stream().filter(e -> e.code().equals(code)).findFirst();
    }

    public static List<RegionDto> all() {
        return ALL.stream().map(Entry::toDto).toList();
    }

    // a region stored on a user/recipe -> DTO (finds its code by country + name)
    public static RegionDto toDto(Region region) {
        if (region == null || region.getName() == null) return null;
        String code = ALL.stream()
                .filter(e -> Objects.equals(e.country(), region.getCountry()) && Objects.equals(e.name(), region.getName()))
                .map(Entry::code)
                .findFirst()
                .orElse(null);
        return new RegionDto(code, region.getCountry(), region.getName(), region.getLatitude(), region.getLongitude());
    }
}
