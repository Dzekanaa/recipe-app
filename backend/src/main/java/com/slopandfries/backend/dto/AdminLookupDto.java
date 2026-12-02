package com.slopandfries.backend.dto;

// Row in the admin table.
// usedBy:      e.g. "3 recipes" or "2 ingredients and 1 user profile", null when unused
// inUseReason: full sentence explaining why it cannot be deleted, null when it can
public record AdminLookupDto(Long id, String name, long usageCount, String usedBy, String inUseReason) {
}
