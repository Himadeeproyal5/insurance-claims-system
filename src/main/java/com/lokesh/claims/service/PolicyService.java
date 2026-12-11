package com.lokesh.claims.service;

import com.lokesh.claims.dto.PolicyDtos.PolicyRequest;
import com.lokesh.claims.dto.PolicyDtos.PolicyResponse;
import com.lokesh.claims.exception.BusinessRuleException;
import com.lokesh.claims.exception.ResourceNotFoundException;
import com.lokesh.claims.model.Customer;
import com.lokesh.claims.model.Policy;
import com.lokesh.claims.model.PolicyStatus;
import com.lokesh.claims.repository.PolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class PolicyService {

    private final PolicyRepository policyRepository;
    private final CustomerService customerService;
    private final Clock clock;

    public PolicyService(PolicyRepository policyRepository, CustomerService customerService, Clock clock) {
        this.policyRepository = policyRepository;
        this.customerService = customerService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PolicyResponse> findAll(Long customerId) {
        List<Policy> policies = (customerId == null)
                ? policyRepository.findAll()
                : policyRepository.findByCustomerIdOrderByStartDateDesc(customerId);
        return policies.stream().map(PolicyResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PolicyResponse findById(Long id) {
        return PolicyResponse.from(getEntity(id));
    }

    public PolicyResponse create(PolicyRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new BusinessRuleException("endDate must be after startDate");
        }
        if (request.annualPremium().compareTo(request.sumInsured()) >= 0) {
            throw new BusinessRuleException("annualPremium must be smaller than sumInsured");
        }
        Customer customer = customerService.getEntity(request.customerId());

        Policy policy = new Policy();
        policy.setCustomer(customer);
        policy.setPolicyType(request.policyType());
        policy.setSumInsured(request.sumInsured());
        policy.setAnnualPremium(request.annualPremium());
        policy.setStartDate(request.startDate());
        policy.setEndDate(request.endDate());
        policy.setStatus(request.endDate().isBefore(LocalDate.now(clock)) ? PolicyStatus.EXPIRED : PolicyStatus.ACTIVE);
        policy.setPolicyNumber(nextPolicyNumber(request.startDate().getYear()));
        return PolicyResponse.from(policyRepository.save(policy));
    }

    public PolicyResponse cancel(Long id) {
        Policy policy = getEntity(id);
        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            throw new BusinessRuleException("Only an ACTIVE policy can be cancelled; this one is " + policy.getStatus());
        }
        policy.setStatus(PolicyStatus.CANCELLED);
        return PolicyResponse.from(policyRepository.save(policy));
    }

    Policy getEntity(Long id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Policy", id));
    }

    /** Builds numbers like POL-2026-0007, skipping any number already used. */
    private String nextPolicyNumber(int year) {
        long seq = policyRepository.count() + 1;
        String candidate;
        do {
            candidate = String.format("POL-%d-%04d", year, seq++);
        } while (policyRepository.existsByPolicyNumber(candidate));
        return candidate;
    }
}
