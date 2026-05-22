package com.selvora.application.outbox;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import com.selvora.domain.user.User;
import com.selvora.infrastructure.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

    private final OutboxEventRepository repository;
    private final EmailNotificationService emailService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 60000) // every minute
    @Transactional
    public void processPendingEvents() {
        List<OutboxEvent> pending = repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING);
        if (pending.isEmpty()) return;

        log.info("Processing {} outbox event(s)", pending.size());

        for (OutboxEvent event : pending) {
            try {
                Map<String, Object> payload = objectMapper.readValue(
                        event.getPayload(), new TypeReference<>() {});

                userRepository.findById(event.getOwnerId())
                        .map(User::getEmail).ifPresent(email -> dispatch(event.getEventType(), email, payload));

                event.setStatus(OutboxEvent.OutboxStatus.PROCESSED);
                event.setProcessedAt(LocalDateTime.now());
            } catch (Exception e) {
                log.error("Failed to process outbox event {}: {}", event.getId(), e.getMessage());
                event.setStatus(OutboxEvent.OutboxStatus.FAILED);
                event.setErrorMessage(e.getMessage());
                event.setProcessedAt(LocalDateTime.now());
            }
            repository.save(event);
        }
    }

    private void dispatch(String eventType, String email, Map<String, Object> p) {
        switch (eventType) {
            case "EMI_PAID" -> emailService.send(email,
                    "EMI Payment Confirmed — " + p.get("loanName"),
                    "Your EMI of ₹" + p.get("paidAmount") + " for " + p.get("loanName") +
                    " (installment #" + p.get("installmentNumber") + ") has been recorded.\n" +
                    "Outstanding principal: ₹" + p.get("outstandingPrincipal") + "\n\n— Selvora");

            case "EMI_DUE_REMINDER" -> emailService.send(email,
                    "EMI Due Reminder — " + p.get("loanName"),
                    "Your EMI of ₹" + p.get("emiAmount") + " for " + p.get("loanName") +
                    " is due on " + p.get("dueDate") + ".\n\n— Selvora");

            case "GOAL_ACHIEVED" -> emailService.send(email,
                    "Goal Achieved! — " + p.get("goalName"),
                    "Congratulations! You have achieved your goal '" + p.get("goalName") + "'.\n" +
                    "Target: ₹" + p.get("targetAmount") + "\n\n— Selvora");

            case "RECURRING_DUE" -> emailService.send(email,
                    "Reminder: " + p.get("eventName") + " due today",
                    "This is a reminder that " + p.get("eventName") +
                    " of ₹" + p.get("amount") + " (" + p.get("eventType") + ") is due today.\n\n— Selvora");

            default -> log.warn("Unknown event type in outbox: {}", eventType);
        }
    }
}
