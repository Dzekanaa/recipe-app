package com.slopandfries.backend.model;

// Status of a Complaint. Only a NEW complaint can change its status.
public enum ComplaintStatus {
    NEW,
    ACCEPTED,
    REJECTED,
    // the reporter took it back before an administrator decided
    WITHDRAWN
}
