package com.selvora.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test using a real PostgreSQL container.
 * Validates the full ledger flow including the invariant that DRAFT transactions
 * do not affect account balances or net worth.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class LedgerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("app.jwt.secret", () -> "selvora-integration-test-secret-key-minimum-64-chars-for-hs512-algo");
        r.add("app.jwt.expiration", () -> "3600000");
        r.add("app.mail.enabled", () -> "false");
        r.add("spring.mail.host", () -> "localhost");
        r.add("spring.mail.port", () -> "25");
        // Disable Actuator mail health contributor — @MockBean JavaMailSender leaves the
        // contributor's bean map empty, which causes a "Beans must not be empty" failure.
        r.add("management.health.mail.enabled", () -> "false");
    }

    @MockitoBean
    JavaMailSender mailSender;

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    void fullLedgerFlow_draftTransactionExcludedFromBalance_postedTransactionIncluded() {
        // ── Register ──────────────────────────────────────────────────────────
        Map<String, String> registerBody = Map.of(
                "username", "integuser",
                "email", "integ@selvora.in",
                "password", "password123"
        );
        ResponseEntity<Map> registerResp = restTemplate.postForEntity(
                "/api/v1/auth/register", registerBody, Map.class);
        assertThat(registerResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // ── Login ─────────────────────────────────────────────────────────────
        Map<String, String> loginBody = Map.of("username", "integuser", "password", "password123");
        ResponseEntity<Map> loginResp = restTemplate.postForEntity(
                "/api/v1/auth/login", loginBody, Map.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = (String) loginResp.getBody().get("token");
        assertThat(token).isNotBlank();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // ── Create accounts ───────────────────────────────────────────────────
        Map<String, String> bankReq = Map.of(
                "accountNumber", "HDFC-001",
                "name", "HDFC Savings",
                "type", "ASSET",
                "subType", "BANK_ACCOUNT"
        );
        ResponseEntity<Map> bankResp = restTemplate.exchange(
                "/api/v1/ledger/accounts", HttpMethod.POST,
                new HttpEntity<>(bankReq, headers), Map.class);
        assertThat(bankResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long bankAccountId = ((Number) bankResp.getBody().get("id")).longValue();

        Map<String, String> incomeReq = Map.of(
                "accountNumber", "SAL-001",
                "name", "Salary Income",
                "type", "INCOME",
                "subType", "SALARY_INCOME"
        );
        ResponseEntity<Map> incomeResp = restTemplate.exchange(
                "/api/v1/ledger/accounts", HttpMethod.POST,
                new HttpEntity<>(incomeReq, headers), Map.class);
        assertThat(incomeResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long salaryAccountId = ((Number) incomeResp.getBody().get("id")).longValue();

        // ── Net worth before any transactions ─────────────────────────────────
        ResponseEntity<Map> netWorthEmpty = restTemplate.exchange(
                "/api/v1/ledger/net-worth", HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        assertThat(netWorthEmpty.getStatusCode()).isEqualTo(HttpStatus.OK);
        BigDecimal emptyNetWorth = new BigDecimal(netWorthEmpty.getBody().get("netWorth").toString());
        assertThat(emptyNetWorth).isEqualByComparingTo(BigDecimal.ZERO);

        // ── Create DRAFT transaction: salary received ─────────────────────────
        Map<String, Object> txnBody = Map.of(
                "description", "May 2026 salary",
                "transactionDate", "2026-05-01",
                "entries", List.of(
                        Map.of("accountId", bankAccountId, "type", "DEBIT", "amount", 100000),
                        Map.of("accountId", salaryAccountId, "type", "CREDIT", "amount", 100000)
                )
        );
        ResponseEntity<Map> txnResp = restTemplate.exchange(
                "/api/v1/ledger/transactions", HttpMethod.POST,
                new HttpEntity<>(txnBody, headers), Map.class);
        assertThat(txnResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(txnResp.getBody().get("status")).isEqualTo("DRAFT");
        Long txnId = ((Number) txnResp.getBody().get("id")).longValue();

        // ── DRAFT must NOT affect net worth ───────────────────────────────────
        ResponseEntity<Map> netWorthDraft = restTemplate.exchange(
                "/api/v1/ledger/net-worth", HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        BigDecimal netWorthAfterDraft = new BigDecimal(netWorthDraft.getBody().get("netWorth").toString());
        assertThat(netWorthAfterDraft).isEqualByComparingTo(BigDecimal.ZERO);

        // ── Post the transaction ──────────────────────────────────────────────
        ResponseEntity<Map> postResp = restTemplate.exchange(
                "/api/v1/ledger/transactions/" + txnId + "/post", HttpMethod.POST,
                new HttpEntity<>(headers), Map.class);
        assertThat(postResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(postResp.getBody().get("status")).isEqualTo("POSTED");

        // ── POSTED transaction must appear in net worth ───────────────────────
        ResponseEntity<Map> netWorthPosted = restTemplate.exchange(
                "/api/v1/ledger/net-worth", HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        assertThat(netWorthPosted.getStatusCode()).isEqualTo(HttpStatus.OK);
        BigDecimal finalNetWorth = new BigDecimal(netWorthPosted.getBody().get("netWorth").toString());
        assertThat(finalNetWorth).isEqualByComparingTo(new BigDecimal("100000"));
    }
}
