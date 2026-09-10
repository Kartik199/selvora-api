package com.selvora.application.recurring;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.recurring.RecurringEvent;
import com.selvora.domain.recurring.RecurringEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringEventProcessor {

    private final RecurringEventRepository repository;
    private final OutboxEventPublisher outboxEventPublisher;

    // Runs in its own transaction per event so one event's failure can never roll back
    // an already-processed sibling from the same daily batch — same isolation pattern as
    // OutboxEventProcessor.processOne().
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOne(Long eventId, LocalDate today) {
        RecurringEvent event = repository.findById(eventId).orElseThrow();

        if (event.getEndDate() != null && today.isAfter(event.getEndDate())) {
            event.setStatus(RecurringEvent.EventStatus.COMPLETED);
            log.info("Recurring event {} completed (past end date)", event.getId());
        } else {
            // Publish notification before advancing the date
            outboxEventPublisher.publish(event.getOwnerId(), "RECURRING", event.getId(), "RECURRING_DUE", Map.of(
                    "eventName", event.getName(),
                    "eventType", event.getEventType().name(),
                    "amount", event.getAmount()
            ));
            LocalDate next = event.nextDueDateAfter(today);
            log.info("Advancing recurring event {} due date: {} → {}", event.getId(), event.getNextDueDate(), next);
            event.setNextDueDate(next);
        }
        repository.save(event);
    }
}
