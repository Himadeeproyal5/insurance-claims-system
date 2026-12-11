package com.lokesh.claims.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimStatusTest {

    @Test
    void submittedClaimCanGoToReviewOrBeRejected() {
        assertTrue(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.UNDER_REVIEW));
        assertTrue(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.REJECTED));
        assertFalse(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.APPROVED));
        assertFalse(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.SETTLED));
    }

    @Test
    void onlyApprovedClaimCanBeSettled() {
        assertTrue(ClaimStatus.APPROVED.canMoveTo(ClaimStatus.SETTLED));
        assertFalse(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.SETTLED));
    }

    @Test
    void finalStatusesCannotMove() {
        for (ClaimStatus next : ClaimStatus.values()) {
            assertFalse(ClaimStatus.SETTLED.canMoveTo(next));
            assertFalse(ClaimStatus.REJECTED.canMoveTo(next));
        }
    }
}
