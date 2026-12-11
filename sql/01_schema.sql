-- =====================================================================
-- Insurance Claims Management System - database schema
-- Works on H2 (MySQL mode) and MySQL 8.
-- Runs at every start-up, so tables are dropped and rebuilt (demo data).
-- =====================================================================

DROP VIEW  IF EXISTS v_claim_details;
DROP TABLE IF EXISTS claims;
DROP TABLE IF EXISTS policies;
DROP TABLE IF EXISTS customers;

CREATE TABLE customers (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name   VARCHAR(100)  NOT NULL,
    email       VARCHAR(120)  NOT NULL,
    phone       VARCHAR(15),
    city        VARCHAR(60),
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_customers_email UNIQUE (email)
);

CREATE TABLE policies (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    policy_number   VARCHAR(20)    NOT NULL,
    customer_id     BIGINT         NOT NULL,
    policy_type     VARCHAR(10)    NOT NULL,
    sum_insured     DECIMAL(12, 2) NOT NULL,
    annual_premium  DECIMAL(10, 2) NOT NULL,
    start_date      DATE           NOT NULL,
    end_date        DATE           NOT NULL,
    status          VARCHAR(10)    NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_policies_number   UNIQUE (policy_number),
    CONSTRAINT fk_policies_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT ck_policies_type     CHECK (policy_type IN ('HEALTH', 'MOTOR', 'LIFE', 'HOME')),
    CONSTRAINT ck_policies_status   CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT ck_policies_amounts  CHECK (sum_insured > 0 AND annual_premium > 0),
    CONSTRAINT ck_policies_dates    CHECK (end_date > start_date)
);

CREATE TABLE claims (
    id               BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    claim_number     VARCHAR(20)    NOT NULL,
    policy_id        BIGINT         NOT NULL,
    incident_date    DATE           NOT NULL,
    claim_amount     DECIMAL(12, 2) NOT NULL,
    approved_amount  DECIMAL(12, 2),
    description      VARCHAR(500),
    remarks          VARCHAR(300),
    status           VARCHAR(15)    NOT NULL DEFAULT 'SUBMITTED',
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_claims_number   UNIQUE (claim_number),
    CONSTRAINT fk_claims_policy   FOREIGN KEY (policy_id) REFERENCES policies (id),
    CONSTRAINT ck_claims_status   CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'SETTLED')),
    CONSTRAINT ck_claims_amount   CHECK (claim_amount > 0),
    CONSTRAINT ck_claims_approved CHECK (approved_amount IS NULL OR approved_amount <= claim_amount)
);

-- Indexes on the columns the app filters and joins on most
CREATE INDEX idx_policies_customer ON policies (customer_id);
CREATE INDEX idx_claims_policy     ON claims (policy_id);
CREATE INDEX idx_claims_status     ON claims (status);

-- One flat view joining all three tables, used for ad-hoc reporting
CREATE VIEW v_claim_details AS
SELECT c.claim_number,
       c.status         AS claim_status,
       c.incident_date,
       c.claim_amount,
       c.approved_amount,
       p.policy_number,
       p.policy_type,
       p.sum_insured,
       cu.full_name     AS customer_name,
       cu.city
FROM claims c
JOIN policies p   ON p.id  = c.policy_id
JOIN customers cu ON cu.id = p.customer_id;
