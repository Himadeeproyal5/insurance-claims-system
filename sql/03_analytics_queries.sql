-- =====================================================================
-- Insurance Claims Management System - analytics queries
-- Database: MySQL 8 (queries 1-9 also run on H2).
-- Run 01_schema.sql and 02_sample_data.sql first.
-- Queries 1-6 are also served by the app at /api/reports/...
-- =====================================================================


-- 1. Overall dashboard numbers (conditional aggregation with CASE)
SELECT COUNT(*)                                                     AS total_claims,
       COALESCE(SUM(claim_amount), 0)                               AS total_claimed,
       COALESCE(SUM(CASE WHEN status IN ('APPROVED', 'SETTLED')
                         THEN approved_amount END), 0)              AS total_approved,
       SUM(CASE WHEN status IN ('SUBMITTED', 'UNDER_REVIEW')
                THEN 1 ELSE 0 END)                                  AS pending_claims,
       ROUND(100.0 * SUM(CASE WHEN status IN ('APPROVED', 'SETTLED') THEN 1 ELSE 0 END)
             / NULLIF(SUM(CASE WHEN status IN ('APPROVED', 'SETTLED', 'REJECTED')
                               THEN 1 ELSE 0 END), 0), 2)           AS approval_rate_pct
FROM claims;


-- 2. Claims per status (GROUP BY)
SELECT status,
       COUNT(*)          AS claim_count,
       SUM(claim_amount) AS total_claimed
FROM claims
GROUP BY status
ORDER BY claim_count DESC;


-- 3. Loss ratio per policy type (two CTEs + LEFT JOIN).
--    Premium and payouts are aggregated separately first; joining policies to claims
--    and then summing premium would count a premium once per claim.
--    (With only 12 demo policies the ratios are very high; a real insurer pools
--    thousands of policies, so one large claim moves the ratio far less.)
WITH premium AS (
    SELECT policy_type,
           COUNT(*)            AS policy_count,
           SUM(annual_premium) AS premium_collected
    FROM policies
    GROUP BY policy_type
),
paid AS (
    SELECT p.policy_type,
           COUNT(c.id)                         AS claim_count,
           COALESCE(SUM(c.approved_amount), 0) AS claims_paid
    FROM policies p
    JOIN claims c ON c.policy_id = p.id
    WHERE c.status IN ('APPROVED', 'SETTLED')
    GROUP BY p.policy_type
)
SELECT pr.policy_type,
       pr.policy_count,
       pr.premium_collected,
       COALESCE(pd.claim_count, 0) AS paid_claim_count,
       COALESCE(pd.claims_paid, 0) AS claims_paid,
       ROUND(100.0 * COALESCE(pd.claims_paid, 0) / pr.premium_collected, 2) AS loss_ratio_pct
FROM premium pr
LEFT JOIN paid pd ON pd.policy_type = pr.policy_type
ORDER BY loss_ratio_pct DESC;


-- 4. Top 5 claimants by amount claimed (3-table JOIN + RANK window function)
SELECT customer_name, city, claim_count, total_claimed, claimant_rank
FROM (
    SELECT cu.full_name                                    AS customer_name,
           cu.city                                         AS city,
           COUNT(c.id)                                     AS claim_count,
           SUM(c.claim_amount)                             AS total_claimed,
           RANK() OVER (ORDER BY SUM(c.claim_amount) DESC) AS claimant_rank
    FROM customers cu
    JOIN policies p ON p.customer_id = cu.id
    JOIN claims c   ON c.policy_id = p.id
    GROUP BY cu.id, cu.full_name, cu.city
) ranked
WHERE claimant_rank <= 5
ORDER BY claimant_rank;


-- 5. Monthly claim trend by incident date
SELECT EXTRACT(YEAR FROM incident_date)  AS incident_year,
       EXTRACT(MONTH FROM incident_date) AS incident_month,
       COUNT(*)                          AS claim_count,
       SUM(claim_amount)                 AS total_claimed
FROM claims
GROUP BY EXTRACT(YEAR FROM incident_date), EXTRACT(MONTH FROM incident_date)
ORDER BY incident_year, incident_month;


-- 6. Active policies that have used at least half their cover (LEFT JOIN + HAVING)
SELECT p.policy_number,
       cu.full_name AS customer_name,
       p.policy_type,
       p.sum_insured,
       COALESCE(SUM(c.approved_amount), 0)                 AS used_cover,
       p.sum_insured - COALESCE(SUM(c.approved_amount), 0) AS remaining_cover,
       ROUND(100.0 * COALESCE(SUM(c.approved_amount), 0) / p.sum_insured, 2) AS utilisation_pct
FROM policies p
JOIN customers cu ON cu.id = p.customer_id
LEFT JOIN claims c ON c.policy_id = p.id AND c.status IN ('APPROVED', 'SETTLED')
WHERE p.status = 'ACTIVE'
GROUP BY p.id, p.policy_number, cu.full_name, p.policy_type, p.sum_insured
HAVING COALESCE(SUM(c.approved_amount), 0) >= 0.5 * p.sum_insured
ORDER BY utilisation_pct DESC;


-- 7. Customers who have never raised a claim (NOT EXISTS subquery)
SELECT cu.id, cu.full_name, cu.city
FROM customers cu
WHERE NOT EXISTS (
    SELECT 1
    FROM policies p
    JOIN claims c ON c.policy_id = p.id
    WHERE p.customer_id = cu.id
)
ORDER BY cu.full_name;


-- 8. Claims above the average claim amount for their policy type (correlated subquery)
SELECT d.claim_number, d.policy_type, d.customer_name, d.claim_amount
FROM v_claim_details d
WHERE d.claim_amount > (
    SELECT AVG(d2.claim_amount)
    FROM v_claim_details d2
    WHERE d2.policy_type = d.policy_type
)
ORDER BY d.policy_type, d.claim_amount DESC;


-- 9. Running total of approved payouts by date, with the gap since the previous payout
--    (SUM() OVER and LAG() window functions)
SELECT claim_number,
       incident_date,
       approved_amount,
       SUM(approved_amount) OVER (ORDER BY incident_date, claim_number) AS running_total_paid,
       LAG(incident_date) OVER (ORDER BY incident_date, claim_number)   AS previous_payout_incident
FROM claims
WHERE status IN ('APPROVED', 'SETTLED')
ORDER BY incident_date, claim_number;


-- 10. Average days from submission to decision, per policy type
--     (only for claims that reached APPROVED, REJECTED or SETTLED)
SELECT p.policy_type,
       COUNT(*) AS decided_claims,
       ROUND(AVG(DATEDIFF(c.updated_at, c.created_at)), 1) AS avg_days_to_decision
FROM claims c
JOIN policies p ON p.id = c.policy_id
WHERE c.status IN ('APPROVED', 'REJECTED', 'SETTLED')
GROUP BY p.policy_type
ORDER BY avg_days_to_decision DESC;
