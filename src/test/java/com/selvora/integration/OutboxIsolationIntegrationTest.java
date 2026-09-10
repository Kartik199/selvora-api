package com.selvora.integration;

import com.selvora.application.outbox.OutboxPoller;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import com.selvora.domain.user.User;
import com.selvora.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the fix for the outbox cascading-rollback bug: each event now
 * commits (or fails) in its own REQUIRES_NEW transaction, so one malformed
 * event in a batch cannot roll back its already-processed siblings and cause
 * them to be re-dispatched on the next poll. This requires a real transaction
 * manager against a real database — a Mockito-based unit test cannot observe
 * actual commit/rollback behavior, since it never goes through Spring's
 * transactional proxy.
 */
@SpringBootTest
@Testcontainers
class OutboxIsolationIntegrationTest {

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
        r.add("management.health.mail.enabled", () -> "false");
    }

    @MockitoBean
    JavaMailSender mailSender;

    @Autowired
    OutboxEventRepository outboxEventRepository;

    @Autowired
    OutboxPoller outboxPoller;

    @Autowired
    UserRepository userRepository;

    @Test
    void oneMalformedEvent_doesNotRollBackAlreadyProcessedSiblingsInSameBatch() {
        User user = userRepository.save(User.builder()
                .username("outboxuser")
                .email("outbox@selvora.in")
                .password("irrelevant-hash")
                .build());

        OutboxEvent good1 = outboxEventRepository.save(pendingEvent(user.getId(), "EMI_PAID",
                "{\"loanName\":\"Car Loan\",\"paidAmount\":14572,\"installmentNumber\":1,\"outstandingPrincipal\":885428}"));

        // Guaranteed to fail objectMapper.readValue(...) inside OutboxEventProcessor.
        OutboxEvent broken = outboxEventRepository.save(pendingEvent(user.getId(), "EMI_PAID",
                "{ this is not valid json"));

        OutboxEvent good2 = outboxEventRepository.save(pendingEvent(user.getId(), "GOAL_ACHIEVED",
                "{\"goalName\":\"Emergency Fund\",\"targetAmount\":500000}"));

        outboxPoller.processPendingEvents();

        OutboxEvent good1After = outboxEventRepository.findById(good1.getId()).orElseThrow();
        OutboxEvent brokenAfter = outboxEventRepository.findById(broken.getId()).orElseThrow();
        OutboxEvent good2After = outboxEventRepository.findById(good2.getId()).orElseThrow();

        // The malformed event was recorded as FAILED, not left dangling or PENDING.
        assertThat(brokenAfter.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.FAILED);
        assertThat(brokenAfter.getErrorMessage()).isNotBlank();

        // Its failure did NOT roll back its siblings' already-committed PROCESSED status —
        // this is the exact regression the fix targets.
        assertThat(good1After.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PROCESSED);
        assertThat(good2After.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PROCESSED);

        // Re-polling must not re-pick-up the already-settled events. Before the fix,
        // the whole batch would still be PENDING here and would be reprocessed
        // (and their emails re-sent) on every subsequent poll.
        outboxPoller.processPendingEvents();
        List<OutboxEvent> stillPending = outboxEventRepository
                .findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING);
        assertThat(stillPending).isEmpty();
    }

    private OutboxEvent pendingEvent(Long ownerId, String eventType, String payload) {
        return OutboxEvent.builder()
                .ownerId(ownerId)
                .aggregateType("LOAN")
                .aggregateId(1L)
                .eventType(eventType)
                .payload(payload)
                .status(OutboxEvent.OutboxStatus.PENDING)
                .build();
    }
}
