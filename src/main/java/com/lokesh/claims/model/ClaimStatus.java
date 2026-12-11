package com.lokesh.claims.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Life cycle of a claim:
 * SUBMITTED -> UNDER_REVIEW -> APPROVED -> SETTLED
 *                           \-> REJECTED
 * Each status knows which statuses it may move to next.
 */
public enum ClaimStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    SETTLED;

    public Set<ClaimStatus> allowedNext() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, REJECTED);
            case UNDER_REVIEW -> EnumSet.of(APPROVED, REJECTED);
            case APPROVED -> EnumSet.of(SETTLED);
            case REJECTED, SETTLED -> EnumSet.noneOf(ClaimStatus.class);
        };
    }

    public boolean canMoveTo(ClaimStatus next) {
        return allowedNext().contains(next);
    }
}
