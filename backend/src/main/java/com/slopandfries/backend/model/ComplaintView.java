package com.slopandfries.backend.model;

import java.util.List;

// The two lists on the admin report page.
public enum ComplaintView {
    // waiting for a decision
    ACTIVE(List.of(ComplaintStatus.NEW)),
    // decided or withdrawn
    PROCESSED(List.of(ComplaintStatus.ACCEPTED, ComplaintStatus.REJECTED, ComplaintStatus.WITHDRAWN));

    private final List<ComplaintStatus> statuses;

    ComplaintView(List<ComplaintStatus> statuses) {
        this.statuses = statuses;
    }

    public List<ComplaintStatus> statuses() {
        return statuses;
    }
}
