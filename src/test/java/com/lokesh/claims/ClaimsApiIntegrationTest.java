package com.lokesh.claims;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Starts the whole application on the in-memory H2 database (schema.sql + data.sql)
 * and calls the real REST endpoints, including every SQL report.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ClaimsApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void sampleDataIsLoaded() throws Exception {
        mvc.perform(get("/api/customers")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(8)));
        mvc.perform(get("/api/policies")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(12)));
        mvc.perform(get("/api/claims")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(16)));
        mvc.perform(get("/api/claims").param("status", "SUBMITTED")).andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void everyReportQueryRuns() throws Exception {
        mvc.perform(get("/api/reports/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_claims").value(16));
        mvc.perform(get("/api/reports/claims-by-status")).andExpect(jsonPath("$", hasSize(5)));
        mvc.perform(get("/api/reports/loss-ratio")).andExpect(jsonPath("$", hasSize(4)));
        mvc.perform(get("/api/reports/top-claimants")).andExpect(jsonPath("$[0].claimant_rank").value(1));
        mvc.perform(get("/api/reports/monthly-trend")).andExpect(jsonPath("$", hasSize(greaterThan(5))));
        mvc.perform(get("/api/reports/cover-utilisation")).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void fullClaimLifeCycle() throws Exception {
        // Policy 4 (MOTOR, 6,00,000 cover, 1,75,000 already settled)
        String body = """
                {"policyId": 4, "incidentDate": "2026-11-15", "claimAmount": 50000, "description": "Side impact"}
                """;
        mvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.claimNumber", startsWith("CLM-")));

        // New claim gets id 17
        mvc.perform(patch("/api/claims/17/review")).andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
        mvc.perform(patch("/api/claims/17/approve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approvedAmount\": 48000, \"remarks\": \"Deductible\"}"))
                .andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(patch("/api/claims/17/settle")).andExpect(jsonPath("$.status").value("SETTLED"));
        mvc.perform(patch("/api/claims/17/settle")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void claimAboveCoverIsRefused() throws Exception {
        // Policy 1 has 5,00,000 cover with 3,10,000 already used
        String body = """
                {"policyId": 1, "incidentDate": "2026-11-15", "claimAmount": 250000, "description": "Too much"}
                """;
        mvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", startsWith("Claim amount")));
    }

    @Test
    void invalidRequestReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"\", \"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void unknownClaimReturns404() throws Exception {
        mvc.perform(get("/api/claims/999")).andExpect(status().isNotFound());
    }
}
