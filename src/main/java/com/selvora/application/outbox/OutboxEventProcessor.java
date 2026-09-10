package com.selvora.application.outbox;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventProcessor {

    private final OutboxEventRepository repository;
    private final EmailNotificationService emailService;
    private final ObjectMapper objectMapper;

    // Runs in its own transaction so one event's failure can never roll back
    // an already-processed sibling from the same poll batch (whose email may
    // already have been sent) and cause it to be re-dispatched on the next poll.
    // ownerEmail is resolved once per poll cycle by OutboxPoller (batched across the
    // whole pending batch), not looked up here per event — avoids an N+1 on user
    // lookups without breaking this method's per-event transaction isolation.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOne(Long eventId, String ownerEmail) {
        OutboxEvent event = repository.findById(eventId).orElseThrow();

        try {
            Map<String, Object> payload = objectMapper.readValue(
                    event.getPayload(), new TypeReference<>() {});

            if (ownerEmail != null) {
                dispatch(event.getEventType(), ownerEmail, payload);
            }

            event.setStatus(OutboxEvent.OutboxStatus.PROCESSED);
        } catch (Exception e) {
            log.error("Failed to process outbox event {}: {}", event.getId(), e.getMessage());
            event.setStatus(OutboxEvent.OutboxStatus.FAILED);
            event.setErrorMessage(e.getMessage());
        }
        event.setProcessedAt(LocalDateTime.now());
        repository.save(event);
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
