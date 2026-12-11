package com.lokesh.claims.controller;

import com.lokesh.claims.dto.ClaimDtos.ClaimResponse;
import com.lokesh.claims.dto.PolicyDtos.PolicyRequest;
import com.lokesh.claims.dto.PolicyDtos.PolicyResponse;
import com.lokesh.claims.service.ClaimService;
import com.lokesh.claims.service.PolicyService;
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

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyService policyService;
    private final ClaimService claimService;

    public PolicyController(PolicyService policyService, ClaimService claimService) {
        this.policyService = policyService;
        this.claimService = claimService;
    }

    /** GET /api/policies or /api/policies?customerId=3 */
    @GetMapping
    public List<PolicyResponse> list(@RequestParam(required = false) Long customerId) {
        return policyService.findAll(customerId);
    }

    @GetMapping("/{id}")
    public PolicyResponse get(@PathVariable Long id) {
        return policyService.findById(id);
    }

    /** All claims raised on one policy. */
    @GetMapping("/{id}/claims")
    public List<ClaimResponse> claims(@PathVariable Long id) {
        return claimService.findByPolicy(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PolicyResponse create(@Valid @RequestBody PolicyRequest request) {
        return policyService.create(request);
    }

    @PatchMapping("/{id}/cancel")
    public PolicyResponse cancel(@PathVariable Long id) {
        return policyService.cancel(id);
    }
}
