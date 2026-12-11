package com.lokesh.claims.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Analytics written in plain SQL and run through JdbcTemplate.
 * The queries use standard SQL (JOIN, GROUP BY, HAVING, CASE, CTE, window functions)
 * so they run unchanged on both H2 and MySQL 8.
 * The same queries, with comments, are in sql/03_analytics_queries.sql.
 */
@Service
public class ReportService {

    static final String SUMMARY_SQL = """
            SELECT COUNT(*)                                                     AS total_claims,
                   COALESCE(SUM(claim_amount), 0)                               AS total_claimed,
                   COALESCE(SUM(CASE WHEN status IN ('APPROVED', 'SETTLED')
                                     THEN approved_amount END), 0)              AS total_approved,
                   SUM(CASE WHEN status IN ('SUBMITTED', 'UNDER_REVIEW')
                            THEN 1 ELSE 0 END)                                  AS pending_claims,
                   ROUND(100.0 * SUM(CASE WHEN status IN ('APPROVED', 'SETTLED') THEN 1 ELSE 0 END)
                         / NULLIF(SUM(CASE WHEN status IN ('APPROVED', 'SETTLED', 'REJECTED')
                                           THEN 1 ELSE 0 END), 0), 2)           AS approval_rate_pct
            FROM claims
            """;

    static final String CLAIMS_BY_STATUS_SQL = """
            SELECT status,
                   COUNT(*)          AS claim_count,
                   SUM(claim_amount) AS total_claimed
            FROM claims
            GROUP BY status
            ORDER BY claim_count DESC
            """;

    /** Loss ratio = money paid out on claims / premium collected, per policy type. */
    static final String LOSS_RATIO_BY_TYPE_SQL = """
            WITH premium AS (
                SELECT policy_type,
                       COUNT(*)            AS policy_count,
                       SUM(annual_premium) AS premium_collected
                FROM policies
                GROUP BY policy_type
            ),
            paid AS (
                SELECT p.policy_type,
                       COUNT(c.id)                   AS claim_count,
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
            ORDER BY loss_ratio_pct DESC
            """;

    static final String TOP_CLAIMANTS_SQL = """
            SELECT customer_name, city, claim_count, total_claimed, claimant_rank
            FROM (
                SELECT cu.full_name                                AS customer_name,
                       cu.city                                     AS city,
                       COUNT(c.id)                                 AS claim_count,
                       SUM(c.claim_amount)                         AS total_claimed,
                       RANK() OVER (ORDER BY SUM(c.claim_amount) DESC) AS claimant_rank
                FROM customers cu
                JOIN policies p ON p.customer_id = cu.id
                JOIN claims c   ON c.policy_id = p.id
                GROUP BY cu.id, cu.full_name, cu.city
            ) ranked
            WHERE claimant_rank <= 5
            ORDER BY claimant_rank
            """;

    static final String MONTHLY_TREND_SQL = """
            SELECT EXTRACT(YEAR FROM incident_date)  AS incident_year,
                   EXTRACT(MONTH FROM incident_date) AS incident_month,
                   COUNT(*)                          AS claim_count,
                   SUM(claim_amount)                 AS total_claimed
            FROM claims
            GROUP BY EXTRACT(YEAR FROM incident_date), EXTRACT(MONTH FROM incident_date)
            ORDER BY incident_year, incident_month
            """;

    /** Active policies that have used at least half of their cover. */
    static final String COVER_UTILISATION_SQL = """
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
            ORDER BY utilisation_pct DESC
            """;

    private final JdbcTemplate jdbcTemplate;

    public ReportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> summary() {
        List<Map<String, Object>> rows = run(SUMMARY_SQL);
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    public List<Map<String, Object>> claimsByStatus() {
        return run(CLAIMS_BY_STATUS_SQL);
    }

    public List<Map<String, Object>> lossRatioByPolicyType() {
        return run(LOSS_RATIO_BY_TYPE_SQL);
    }

    public List<Map<String, Object>> topClaimants() {
        return run(TOP_CLAIMANTS_SQL);
    }

    public List<Map<String, Object>> monthlyTrend() {
        return run(MONTHLY_TREND_SQL);
    }

    public List<Map<String, Object>> coverUtilisation() {
        return run(COVER_UTILISATION_SQL);
    }

    /**
     * H2 returns column names in UPPER CASE and MySQL keeps them as written,
     * so keys are lower-cased to give the same JSON on both databases.
     */
    private List<Map<String, Object>> run(String sql) {
        return jdbcTemplate.queryForList(sql).stream()
                .map(ReportService::lowerCaseKeys)
                .toList();
    }

    private static Map<String, Object> lowerCaseKeys(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> out.put(k.toLowerCase(Locale.ROOT), v));
        return out;
    }
}
