package com.privacyassistant;

import com.privacyassistant.ai.LocalPiiSanitizer;
import com.privacyassistant.common.AesEncryptionService;
import com.privacyassistant.privacy.DifferentialPrivacyEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PrivacyEngineAndApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DifferentialPrivacyEngine dpEngine;

    @Autowired
    private AesEncryptionService aesService;

    @Autowired
    private LocalPiiSanitizer localSanitizer;

    @Test
    void dpEngineLaplaceAndGaussianUnitTests() {
        var laplace = dpEngine.applyLaplace(120.0, 1.0, 0.5);
        assertThat(laplace.mechanism()).isEqualTo("LAPLACE");
        assertThat(laplace.trueValue()).isEqualTo(120.0);
        assertThat(laplace.noisyValue()).isGreaterThanOrEqualTo(0.0);

        var gaussian = dpEngine.applyGaussian(120.0, 1.0, 1.0, 1e-5);
        assertThat(gaussian.mechanism()).isEqualTo("GAUSSIAN");
        assertThat(gaussian.delta()).isEqualTo(1e-5);

        String encrypted = aesService.encrypt("{\"ssn\":\"123-45-6789\"}");
        assertThat(encrypted).doesNotContain("123-45-6789");
        assertThat(aesService.decrypt(encrypted)).isEqualTo("{\"ssn\":\"123-45-6789\"}");

        String filtered = localSanitizer.filterOutputLeaks("Contact john@example.com or 987-654-3210");
        assertThat(filtered).contains("[REDACTED_EMAIL]").contains("[REDACTED_PHONE]");
    }

    @Test
    void endToEndTestCasesTc001ThroughTc010() throws Exception {
        // TC-001: Register new user & get JWT
        String regJson = """
                {"name":"Test Student","email":"student.test@example.com","password":"Password@123"}
                """;
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode regNode = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String jwt = regNode.get("token").asString();

        // TC-002: Login with invalid credentials -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"aadinamdev7@gmail.com\",\"password\":\"wrongpassword\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("401 Unauthorized"));

        // Login as seeded primary user (has 5 datasets including health_records=120)
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"aadinamdev7@gmail.com\",\"password\":\"Secure@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String userJwt = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asString();

        // TC-003: Laplace Mechanism Numerical Query
        mockMvc.perform(post("/api/privacy/laplace-query")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"queryType\":\"count\",\"epsilon\":0.5,\"dataset\":\"health_records\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalCount").value(120))
                .andExpect(jsonPath("$.noisyCount").isNumber())
                .andExpect(jsonPath("$.mechanism").value("LAPLACE"));

        // TC-004: Privacy Budget Exhaustion (51st query check)
        mockMvc.perform(post("/api/privacy/check-budget")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"USR101\",\"queryNumber\":51}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(false))
                .andExpect(jsonPath("$.message").value("Privacy budget exhausted"));

        // TC-005: AI Assistant Natural Language Query
        mockMvc.perform(post("/api/ai/query")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"What data do I have?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value(org.hamcrest.Matchers.containsString("5 personal datasets")));

        // TC-006: Access Policy Grant & Revoke
        mockMvc.perform(put("/api/access-control/manage")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"grant\",\"userId\":\"USR102\",\"resource\":\"financial_data\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Access granted successfully"));

        mockMvc.perform(put("/api/access-control/manage")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"revoke\",\"userId\":\"USR102\",\"resource\":\"financial_data\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Access revoked successfully"));

        // TC-007: Membership Inference Attack Simulation
        mockMvc.perform(post("/api/security/membership-attack-test")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observations\":1000,\"epsilon\":0.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attackAccuracyValue").value(org.hamcrest.Matchers.lessThan(60.0)))
                .andExpect(jsonPath("$.benchmarks.length()").value(5));

        // TC-008: Audit Report Generation (JSON + PDF download)
        mockMvc.perform(get("/api/audit/generate-report")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report").value("audit_report.pdf"))
                .andExpect(jsonPath("$.status").value("Generated"));

        MvcResult pdfResult = mockMvc.perform(get("/api/audit/generate-report?download=true")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(pdfResult.getResponse().getContentAsByteArray().length).isGreaterThan(500);

        // TC-010: SQL Injection Attempt blocked
        mockMvc.perform(post("/api/database/search")
                        .header("Authorization", "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"' OR 1=1 --\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid input detected"));

        // Chapter 8 Redaction & Risk Score (Standard mode + Strict DP mode)
        String sampleText = "My name is John Abraham. I am studying in Oriental College of Technology. " +
                "My branch is CSE and I am currently in 8th semester. I am living currently in Bhopal, " +
                "and hobbies include dancing and watching cricket.";
        mockMvc.perform(post("/api/redaction/analyze")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("rawText", sampleText, "epsilon", 1.0, "strictMode", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redactedContent").value(org.hamcrest.Matchers.containsString("[REDACTED_NAME]")))
                .andExpect(jsonPath("$.redactedContent").value(org.hamcrest.Matchers.containsString("[REDACTED_INSTITUTE]")))
                .andExpect(jsonPath("$.redactedContent").value(org.hamcrest.Matchers.containsString("[REDACTED_LOCATION]")))
                .andExpect(jsonPath("$.redactedContent").value(org.hamcrest.Matchers.containsString("living currently in")))
                .andExpect(jsonPath("$.truePiiCount").value(3))
                .andExpect(jsonPath("$.riskMetric").isNumber());

        // Strict mode hides truePiiCount
        mockMvc.perform(post("/api/redaction/analyze")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("rawText", sampleText, "epsilon", 1.0, "strictMode", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truePiiCount").doesNotExist())
                .andExpect(jsonPath("$.strictMode").value(true));

        // RBAC check: regular user cannot access /api/admin/reset-budget
        mockMvc.perform(post("/api/admin/reset-budget")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"USR101\"}"))
                .andExpect(status().isForbidden());
    }
}
