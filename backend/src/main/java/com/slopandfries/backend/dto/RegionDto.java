package com.slopandfries.backend.dto;

// code: key from RegionCatalog (null if the stored region is not in the catalog anymore)
public record RegionDto(String code, String country, String name, Double latitude, Double longitude) {
}
