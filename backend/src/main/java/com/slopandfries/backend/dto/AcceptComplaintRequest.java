package com.slopandfries.backend.dto;

// Body of POST /api/admin/complaints/{id}/accept; missing = keep the content
public record AcceptComplaintRequest(boolean removeContent) {
}
