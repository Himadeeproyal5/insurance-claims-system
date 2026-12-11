package com.lokesh.claims.repository;

import com.lokesh.claims.model.Policy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyRepository extends JpaRepository<Policy, Long> {

    List<Policy> findByCustomerIdOrderByStartDateDesc(Long customerId);

    boolean existsByPolicyNumber(String policyNumber);
}
