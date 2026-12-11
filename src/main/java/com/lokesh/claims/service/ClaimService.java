package com.lokesh.claims.service;

import com.lokesh.claims.dto.ClaimDtos.ApprovalRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimResponse;
import com.lokesh.claims.dto.ClaimDtos.RejectionRequest;
import com.lokesh.claims.exception.BusinessRuleException;
import com.lokesh.claims.exception.ResourceNotFoundException;
import com.lokesh.claims.model.Claim;
import com.lokesh.claims.model.ClaimStatus;
import com.lokesh.claims.model.Policy;
import com.lokesh.claims.repository.ClaimRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

/**
 * Core business logic. A claim is accepted only if:
 *  1. the incident date is not in the future,
 *  2. the policy was ACTIVE and covered that date,
 *  3. the amount does not exceed the cover still left on the policy.
 * After that the claim moves through the status workflow defined in ClaimStatus.
 */
@Service
@Transactional
public class ClaimService {

    /** Statuses whose approved amount has already used up part of the policy's cover. */
    static final EnumSet<ClaimStatus> COMMITTED = EnumSet.of(ClaimStatus.APPROVED, ClaimStatus.SETTLED);

    private final ClaimRepository claimRepository;
    private final PolicyService policyService;
    private final Clock clock;

    public ClaimService(ClaimRepository claimRepository, PolicyService policyService, Clock clock) {
        this.claimRepository = claimRepository;
        this.policyService = policyService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> findAll(ClaimStatus status) {
        List<Claim> claims = (status == null)
                ? claimRepository.findAllByOrderByCreatedAtDesc()
                : claimRepository.findByStatusOrderByCreatedAtDesc(status);
        return claims.stream().map(ClaimResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ClaimResponse findById(Long id) {
        return ClaimResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> findByPolicy(Long policyId) {
        policyService.getEntity(policyId); // 404 if the policy does not exist
        return claimRepository.findByPolicyIdOrderByIncidentDateDesc(policyId)
                .stream().map(ClaimResponse::from).toList();
    }

    public ClaimResponse submit(ClaimRequest request) {
        LocalDate today = LocalDate.now(clock);
        if (request.incidentDate().isAfter(today)) {
            throw new BusinessRuleException("incidentDate cannot be in the future");
        }

        Policy policy = policyService.getEntity(request.policyId());
        if (!policy.covers(request.incidentDate())) {
            throw new BusinessRuleException("Policy " + policy.getPolicyNumber()
                    + " did not cover " + request.incidentDate()
                    + " (status " + policy.getStatus() + ", cover "
                    + policy.getStartDate() + " to " + policy.getEndDate() + ")");
        }

        BigDecimal remaining = remainingCover(policy);
        if (request.claimAmount().compareTo(remaining) > 0) {
            throw new BusinessRuleException("Claim amount " + request.claimAmount()
                    + " exceeds the remaining cover of " + remaining
                    + " on policy " + policy.getPolicyNumber());
        }

        Claim claim = new Claim();
        claim.setPolicy(policy);
        claim.setIncidentDate(request.incidentDate());
        claim.setClaimAmount(request.claimAmount());
        claim.setDescription(request.description().trim());
        claim.setStatus(ClaimStatus.SUBMITTED);
        claim.setClaimNumber(nextClaimNumber(today.getYear()));
        return ClaimResponse.from(claimRepository.save(claim));
    }

    public ClaimResponse startReview(Long id) {
        Claim claim = getEntity(id);
        moveTo(claim, ClaimStatus.UNDER_REVIEW);
        return ClaimResponse.from(claimRepository.save(claim));
    }

    public ClaimResponse approve(Long id, ApprovalRequest request) {
        Claim claim = getEntity(id);
        BigDecimal amount = request.approvedAmount();

        if (amount.compareTo(claim.getClaimAmount()) > 0) {
            throw new BusinessRuleException("Approved amount " + amount
                    + " cannot be more than the claimed amount " + claim.getClaimAmount());
        }
        BigDecimal remaining = remainingCover(claim.getPolicy());
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessRuleException("Approved amount " + amount
                    + " exceeds the remaining cover of " + remaining);
        }

        moveTo(claim, ClaimStatus.APPROVED);
        claim.setApprovedAmount(amount);
        claim.setRemarks(request.remarks());
        return ClaimResponse.from(claimRepository.save(claim));
    }

    public ClaimResponse reject(Long id, RejectionRequest request) {
        Claim claim = getEntity(id);
        moveTo(claim, ClaimStatus.REJECTED);
        claim.setApprovedAmount(BigDecimal.ZERO);
        claim.setRemarks(request.remarks().trim());
        return ClaimResponse.from(claimRepository.save(claim));
    }

    public ClaimResponse settle(Long id) {
        Claim claim = getEntity(id);
        moveTo(claim, ClaimStatus.SETTLED);
        return ClaimResponse.from(claimRepository.save(claim));
    }

    /** Sum insured minus everything already approved or settled on the policy. */
    BigDecimal remainingCover(Policy policy) {
        BigDecimal used = claimRepository.sumApprovedAmount(policy.getId(), COMMITTED);
        return policy.getSumInsured().subtract(used == null ? BigDecimal.ZERO : used);
    }

    private static void moveTo(Claim claim, ClaimStatus next) {
        if (!claim.getStatus().canMoveTo(next)) {
            throw new BusinessRuleException("Claim " + claim.getClaimNumber() + " is " + claim.getStatus()
                    + " and cannot move to " + next + ". Allowed next: " + claim.getStatus().allowedNext());
        }
        claim.setStatus(next);
    }

    private Claim getEntity(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim", id));
    }

    /** Builds numbers like CLM-2026-0012, skipping any number already used. */
    private String nextClaimNumber(int year) {
        long seq = claimRepository.count() + 1;
        String candidate;
        do {
            candidate = String.format("CLM-%d-%04d", year, seq++);
        } while (claimRepository.existsByClaimNumber(candidate));
        return candidate;
    }
}
