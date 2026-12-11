package com.lokesh.claims.service;

import com.lokesh.claims.dto.ClaimDtos.ApprovalRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimResponse;
import com.lokesh.claims.exception.BusinessRuleException;
import com.lokesh.claims.model.Claim;
import com.lokesh.claims.model.ClaimStatus;
import com.lokesh.claims.model.Customer;
import com.lokesh.claims.model.Policy;
import com.lokesh.claims.model.PolicyStatus;
import com.lokesh.claims.model.PolicyType;
import com.lokesh.claims.repository.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the claim rules. Repositories are mocked, so no database is needed. */
class ClaimServiceTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    private ClaimRepository claimRepository;
    private PolicyService policyService;
    private ClaimService claimService;
    private Policy policy;

    @BeforeEach
    void setUp() {
        claimRepository = mock(ClaimRepository.class);
        policyService = mock(PolicyService.class);
        Clock fixed = Clock.fixed(TODAY.atStartOfDay(IST).toInstant(), IST);
        claimService = new ClaimService(claimRepository, policyService, fixed);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setFullName("Test Customer");

        policy = new Policy();
        policy.setId(10L);
        policy.setPolicyNumber("POL-2026-0001");
        policy.setCustomer(customer);
        policy.setPolicyType(PolicyType.HEALTH);
        policy.setSumInsured(new BigDecimal("500000"));
        policy.setAnnualPremium(new BigDecimal("12000"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus(PolicyStatus.ACTIVE);

        when(policyService.getEntity(10L)).thenReturn(policy);
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(claimRepository.existsByClaimNumber(anyString())).thenReturn(false);
    }

    private void alreadyUsed(String amount) {
        when(claimRepository.sumApprovedAmount(eq(10L), any())).thenReturn(new BigDecimal(amount));
    }

    @Test
    void validClaimIsSubmitted() {
        alreadyUsed("0");
        when(claimRepository.count()).thenReturn(4L);

        ClaimResponse response = claimService.submit(new ClaimRequest(
                10L, LocalDate.of(2026, 11, 1), new BigDecimal("150000"), "Surgery"));

        assertEquals(ClaimStatus.SUBMITTED, response.status());
        assertEquals("CLM-2026-0005", response.claimNumber());
    }

    @Test
    void claimAboveRemainingCoverIsRejected() {
        alreadyUsed("400000"); // only 100,000 left

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> claimService.submit(
                new ClaimRequest(10L, LocalDate.of(2026, 11, 1), new BigDecimal("150000"), "Surgery")));

        assertTrue(ex.getMessage().contains("remaining cover"));
        verify(claimRepository, never()).save(any());
    }

    @Test
    void incidentOutsideCoverPeriodIsRejected() {
        alreadyUsed("0");
        assertThrows(BusinessRuleException.class, () -> claimService.submit(
                new ClaimRequest(10L, LocalDate.of(2025, 12, 20), new BigDecimal("1000"), "Before cover")));
    }

    @Test
    void cancelledPolicyCannotBeClaimed() {
        alreadyUsed("0");
        policy.setStatus(PolicyStatus.CANCELLED);
        assertThrows(BusinessRuleException.class, () -> claimService.submit(
                new ClaimRequest(10L, LocalDate.of(2026, 6, 1), new BigDecimal("1000"), "Any")));
    }

    @Test
    void futureIncidentDateIsRejected() {
        assertThrows(BusinessRuleException.class, () -> claimService.submit(
                new ClaimRequest(10L, TODAY.plusDays(1), new BigDecimal("1000"), "Future")));
    }

    @Test
    void claimMustBeReviewedBeforeApproval() {
        Claim claim = claimWithStatus(ClaimStatus.SUBMITTED);
        alreadyUsed("0");

        assertThrows(BusinessRuleException.class,
                () -> claimService.approve(1L, new ApprovalRequest(new BigDecimal("1000"), null)));
        assertEquals(ClaimStatus.SUBMITTED, claim.getStatus());
    }

    @Test
    void approvedAmountCannotExceedClaimedAmount() {
        claimWithStatus(ClaimStatus.UNDER_REVIEW);
        alreadyUsed("0");

        assertThrows(BusinessRuleException.class,
                () -> claimService.approve(1L, new ApprovalRequest(new BigDecimal("60000"), null)));
    }

    @Test
    void reviewedClaimIsApprovedThenSettled() {
        Claim claim = claimWithStatus(ClaimStatus.UNDER_REVIEW);
        alreadyUsed("0");

        claimService.approve(1L, new ApprovalRequest(new BigDecimal("45000"), "Deductible applied"));
        assertEquals(ClaimStatus.APPROVED, claim.getStatus());
        assertEquals(new BigDecimal("45000"), claim.getApprovedAmount());

        claimService.settle(1L);
        assertEquals(ClaimStatus.SETTLED, claim.getStatus());
    }

    private Claim claimWithStatus(ClaimStatus status) {
        Claim claim = new Claim();
        claim.setId(1L);
        claim.setClaimNumber("CLM-2026-0001");
        claim.setPolicy(policy);
        claim.setIncidentDate(LocalDate.of(2026, 10, 1));
        claim.setClaimAmount(new BigDecimal("50000"));
        claim.setStatus(status);
        when(claimRepository.findById(1L)).thenReturn(Optional.of(claim));
        return claim;
    }
}
