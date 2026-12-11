# Insurance Claims Management System

A full-stack web application for an insurance company to manage **customers, policies and claims**.
It enforces real insurance rules (cover period, remaining sum insured, an approval workflow) and
produces management reports with hand-written SQL.

**Stack:** Java 17 · Spring Boot 3 (Web, Data JPA, Validation) · Hibernate · SQL (H2 / MySQL 8) ·
JdbcTemplate · JUnit 5 + Mockito · HTML5, CSS3, JavaScript (fetch API)

---

## Features

| Area | What it does |
|---|---|
| Customers | Create, update, search by name; email must be unique; Indian mobile number validation |
| Policies | HEALTH / MOTOR / LIFE / HOME policies with sum insured, premium and cover period; auto-numbered (`POL-2026-0013`); cancel an active policy |
| Claims | Submit a claim and move it through **SUBMITTED → UNDER_REVIEW → APPROVED → SETTLED** (or **REJECTED**) |
| Business rules | A claim is refused if the incident date is in the future, outside the policy's cover period, on a cancelled or expired policy, or larger than the cover still left. Approved amount can't exceed the claimed amount. Illegal status jumps are blocked. |
| Reports (SQL) | Dashboard totals and approval rate, claims by status, loss ratio by policy type, top claimants (`RANK()`), monthly trend, policies with 50%+ cover used |
| Error handling | One JSON error format for every failure: 400 validation (with per-field messages), 404 not found, 409 duplicate, 422 business-rule violation |
| Front end | Single-page dashboard served by Spring Boot: tabs for dashboard, claims, policies, customers, reports |

## Architecture

```
Browser (HTML/CSS/JS)
      │  JSON over HTTP
      ▼
Controller layer   ─ CustomerController, PolicyController, ClaimController, ReportController
      │  DTOs (Java records + Bean Validation)
      ▼
Service layer      ─ CustomerService, PolicyService, ClaimService (business rules), ReportService
      │
      ▼
Repository layer   ─ Spring Data JPA repositories (+ JPQL @Query)   │   JdbcTemplate (native SQL reports)
      │
      ▼
Database           ─ H2 in-memory by default, MySQL 8 with the "mysql" profile
```

**Database design:** `customers 1──* policies 1──* claims`, with primary and foreign keys,
unique constraints (email, policy number, claim number), CHECK constraints (allowed statuses, positive
amounts, end date after start date, approved ≤ claimed), indexes on the join and filter columns, and a
reporting view `v_claim_details`.

## How to run

You need **JDK 17 or newer**. Easiest: open the folder in **IntelliJ IDEA** (it includes Maven), wait for
it to download the dependencies, then run `ClaimsApplication`.

From a terminal with Maven installed:

```bash
mvn spring-boot:run        # start the app
mvn test                   # run the unit + integration tests
```

Then open:

- **http://localhost:8080** for the dashboard
- **http://localhost:8080/h2-console** for the database (JDBC URL `jdbc:h2:mem:claimsdb`, user `sa`, no password)

To use MySQL instead: create a database `claimsdb`, set your password in the `MYSQL_PASSWORD`
environment variable, and run `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`.
The tables and sample data are recreated at every start.

## REST API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/customers?name=` | List or search customers |
| GET / POST / PUT | `/api/customers`, `/api/customers/{id}` | Read, create, update a customer |
| GET | `/api/policies?customerId=` | List policies (optionally for one customer) |
| POST | `/api/policies` | Create a policy |
| PATCH | `/api/policies/{id}/cancel` | Cancel an active policy |
| GET | `/api/policies/{id}/claims` | Claims on one policy |
| GET | `/api/claims?status=` | List claims (optionally by status) |
| POST | `/api/claims` | Submit a claim |
| PATCH | `/api/claims/{id}/review` · `/approve` · `/reject` · `/settle` | Move a claim through the workflow |
| GET | `/api/reports/summary` · `/claims-by-status` · `/loss-ratio` · `/top-claimants` · `/monthly-trend` · `/cover-utilisation` | SQL reports |

Example:

```bash
curl -X POST http://localhost:8080/api/claims -H "Content-Type: application/json" \
  -d '{"policyId": 4, "incidentDate": "2026-11-15", "claimAmount": 50000, "description": "Side impact"}'
```

## SQL files (`/sql`)

| File | Contents |
|---|---|
| `01_schema.sql` | Tables, keys, CHECK constraints, indexes, view |
| `02_sample_data.sql` | 8 customers, 12 policies, 16 claims |
| `03_analytics_queries.sql` | 10 queries: CASE aggregation, GROUP BY/HAVING, multi-table JOINs, CTEs, `RANK()`, `SUM() OVER`, `LAG()`, correlated and `NOT EXISTS` subqueries, date arithmetic |

## Tests

- `ClaimStatusTest`: the workflow's allowed transitions
- `ClaimServiceTest`: business rules with mocked repositories and a fixed clock (Mockito)
- `ClaimsApiIntegrationTest`: starts the whole app on H2 and calls the real endpoints, including every SQL report

## Design decisions worth knowing

- **DTOs instead of entities in the API.** Records such as `ClaimResponse` stop lazy-loaded JPA relations from
  leaking into JSON and let the request and database shapes evolve separately.
- **The schema lives in SQL files, not in Hibernate** (`ddl-auto=none`), so constraints like
  `approved_amount <= claim_amount` are enforced by the database as well as by Java.
- **A `Clock` bean** gives the services "today", so tests can pin the date.
- **Reports use JdbcTemplate** with standard SQL so the same queries run on H2 and MySQL.
- **Remaining cover** = sum insured − approved amounts of APPROVED/SETTLED claims, computed by a JPQL
  aggregate query at submission and at approval.
