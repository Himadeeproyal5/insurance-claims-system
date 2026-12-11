package com.lokesh.claims.dto;

import com.lokesh.claims.model.Policy;
import com.lokesh.claims.model.PolicyStatus;
import com.lokesh.claims.model.PolicyType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Request and response shapes for the policy API. */
public final class PolicyDtos {

    private PolicyDtos() {
    }

    public record PolicyRequest(
            @NotNull(message = "customerId is required")
            Long customerId,

            @NotNull(message = "policyType is required")
            PolicyType policyType,

            @NotNull(message = "sumInsured is required")
            @DecimalMin(value = "10000.00", message = "sumInsured must be at least 10,000")
            BigDecimal sumInsured,

            @NotNull(message = "annualPremium is required")
            @DecimalMin(value = "1.00", message = "annualPremium must be positive")
            BigDecimal annualPremium,

            @NotNull(message = "startDate is required")
            LocalDate startDate,

            @NotNull(message = "endDate is required")
            LocalDate endDate) {
    }

    public record PolicyResponse(
            Long id,
            String policyNumber,
            Long customerId,
            String customerName,
            PolicyType policyType,
            BigDecimal sumInsured,
            BigDecimal annualPremium,
            LocalDate startDate,
            LocalDate endDate,
            PolicyStatus status) {

        public static PolicyResponse from(Policy p) {
            return new PolicyResponse(p.getId(), p.getPolicyNumber(),
                    p.getCustomer().getId(), p.getCustomer().getFullName(),
                    p.getPolicyType(), p.getSumInsured(), p.getAnnualPremium(),
                    p.getStartDate(), p.getEndDate(), p.getStatus());
        }
    }
}
