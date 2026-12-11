package com.lokesh.claims.dto;

import com.lokesh.claims.model.Claim;
import com.lokesh.claims.model.ClaimStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Request and response shapes for the claim API. */
public final class ClaimDtos {

    private ClaimDtos() {
    }

    public record ClaimRequest(
            @NotNull(message = "policyId is required")
            Long policyId,

            @NotNull(message = "incidentDate is required")
            @PastOrPresent(message = "incidentDate cannot be in the future")
            LocalDate incidentDate,

            @NotNull(message = "claimAmount is required")
            @DecimalMin(value = "1.00", message = "claimAmount must be positive")
            BigDecimal claimAmount,

            @NotBlank(message = "description is required")
            @Size(max = 500, message = "description must be at most 500 characters")
            String description) {
    }

    /** Body for the approve action. */
    public record ApprovalRequest(
            @NotNull(message = "approvedAmount is required")
            @DecimalMin(value = "1.00", message = "approvedAmount must be positive")
            BigDecimal approvedAmount,

            @Size(max = 300, message = "remarks must be at most 300 characters")
            String remarks) {
    }

    /** Body for the reject action: a reason is mandatory. */
    public record RejectionRequest(
            @NotBlank(message = "A reason is required to reject a claim")
            @Size(max = 300, message = "remarks must be at most 300 characters")
            String remarks) {
    }

    public record ClaimResponse(
            Long id,
            String claimNumber,
            Long policyId,
            String policyNumber,
            String customerName,
            LocalDate incidentDate,
            BigDecimal claimAmount,
            BigDecimal approvedAmount,
            String description,
            String remarks,
            ClaimStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static ClaimResponse from(Claim c) {
            return new ClaimResponse(c.getId(), c.getClaimNumber(),
                    c.getPolicy().getId(), c.getPolicy().getPolicyNumber(),
                    c.getPolicy().getCustomer().getFullName(),
                    c.getIncidentDate(), c.getClaimAmount(), c.getApprovedAmount(),
                    c.getDescription(), c.getRemarks(), c.getStatus(),
                    c.getCreatedAt(), c.getUpdatedAt());
        }
    }
}
