package com.slopandfries.backend.model;

// Why something was reported. The labels shown to users are in complaint.model.ts on the frontend.
public enum ComplaintReason {
    INAPPROPRIATE_CONTENT,
    UNSAFE_INSTRUCTIONS,
    FALSE_INFORMATION,
    SPAM,
    COPYRIGHT,
    OTHER
}
