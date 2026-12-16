package com.slopandfries.backend.dto;

// One place found by Nominatim (OpenStreetMap). Names are in English.
public record GeocodingResultDto(
        String displayName,
        String country,
        String region,
        String city,
        double latitude,
        double longitude) {
}
