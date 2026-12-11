package com.lokesh.claims.repository;

import com.lokesh.claims.model.Claim;
import com.lokesh.claims.model.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    List<Claim> findAllByOrderByCreatedAtDesc();

    List<Claim> findByStatusOrderByCreatedAtDesc(ClaimStatus status);

    List<Claim> findByPolicyIdOrderByIncidentDateDesc(Long policyId);

    boolean existsByClaimNumber(String claimNumber);

    /**
     * Total money already committed on a policy (approved or settled claims).
     * Used to work out how much cover is left before accepting or approving a new claim.
     */
    @Query("""
            SELECT COALESCE(SUM(c.approvedAmount), 0)
            FROM Claim c
            WHERE c.policy.id = :policyId
              AND c.status IN :statuses
            """)
    BigDecimal sumApprovedAmount(@Param("policyId") Long policyId,
                                 @Param("statuses") Collection<ClaimStatus> statuses);
}
