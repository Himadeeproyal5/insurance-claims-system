package com.lokesh.claims.controller;

import com.lokesh.claims.dto.ClaimDtos.ApprovalRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimRequest;
import com.lokesh.claims.dto.ClaimDtos.ClaimResponse;
import com.lokesh.claims.dto.ClaimDtos.RejectionRequest;
import com.lokesh.claims.model.ClaimStatus;
import com.lokesh.claims.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Claim workflow endpoints:
 * POST  /api/claims               submit a claim
 * PATCH /api/claims/{id}/review   SUBMITTED    -> UNDER_REVIEW
 * PATCH /api/claims/{id}/approve  UNDER_REVIEW -> APPROVED
 * PATCH /api/claims/{id}/reject   SUBMITTED/UNDER_REVIEW -> REJECTED
 * PATCH /api/claims/{id}/settle   APPROVED     -> SETTLED
 */
@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /** GET /api/claims or /api/claims?status=UNDER_REVIEW */
    @GetMapping
    public List<ClaimResponse> list(@RequestParam(required = false) ClaimStatus status) {
        return claimService.findAll(status);
    }

    @GetMapping("/{id}")
    public ClaimResponse get(@PathVariable Long id) {
        return claimService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse submit(@Valid @RequestBody ClaimRequest request) {
        return claimService.submit(request);
    }

    @PatchMapping("/{id}/review")
    public ClaimResponse review(@PathVariable Long id) {
        return claimService.startReview(id);
    }

    @PatchMapping("/{id}/approve")
    public ClaimResponse approve(@PathVariable Long id, @Valid @RequestBody ApprovalRequest request) {
        return claimService.approve(id, request);
    }

    @PatchMapping("/{id}/reject")
    public ClaimResponse reject(@PathVariable Long id, @Valid @RequestBody RejectionRequest request) {
        return claimService.reject(id, request);
    }

    @PatchMapping("/{id}/settle")
    public ClaimResponse settle(@PathVariable Long id) {
        return claimService.settle(id);
    }
}
