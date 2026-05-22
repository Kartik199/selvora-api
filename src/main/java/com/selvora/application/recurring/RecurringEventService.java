package com.selvora.application.recurring;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.recurring.RecurringEvent;
import com.selvora.domain.recurring.RecurringEventRepository;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.recurring.CreateRecurringEventRequest;
import com.selvora.presentation.dto.recurring.RecurringEventResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecurringEventService {

    private final RecurringEventRepository repository;
    private final OutboxEventPublisher outboxEventPublisher;

    @Transactional
    public RecurringEventResponse create(Long userId, CreateRecurringEventRequest request) {
        RecurringEvent event = RecurringEvent.builder()
                .ownerId(userId)
                .name(request.getName())
                .eventType(RecurringEvent.EventType.valueOf(request.getEventType()))
                .amount(request.getAmount())
                .frequency(RecurringEvent.Frequency.valueOf(request.getFrequency()))
                .nextDueDate(request.getNextDueDate())
                .endDate(request.getEndDate())
                .accountId(request.getAccountId())
                .loanId(request.getLoanId())
                .assetId(request.getAssetId())
                .status(RecurringEvent.EventStatus.ACTIVE)
                .notes(request.getNotes())
                .build();
        RecurringEvent saved = repository.save(event);
        log.info("Recurring event created: {} for user {}", saved.getName(), userId);
        return RecurringEventResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RecurringEventResponse> getAll(Long userId) {
        return repository.findByOwnerIdOrderByNextDueDateAsc(userId).stream()
                .map(RecurringEventResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RecurringEventResponse get(Long userId, Long id) {
        return RecurringEventResponse.from(requireOwned(userId, id));
    }

    @Transactional
    public RecurringEventResponse updateStatus(Long userId, Long id, String status) {
        RecurringEvent event = requireOwned(userId, id);
        event.setStatus(RecurringEvent.EventStatus.valueOf(status));
        return RecurringEventResponse.from(repository.save(event));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        RecurringEvent event = requireOwned(userId, id);
        repository.delete(event);
        log.info("Recurring event {} deleted by user {}", id, userId);
    }

    // Runs daily at 8 AM — advances nextDueDate for events that have passed
    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void advanceDueDates() {
        LocalDate today = LocalDate.now();
        List<RecurringEvent> due = repository.findByStatusAndNextDueDateLessThanEqual(
                RecurringEvent.EventStatus.ACTIVE, today);

        for (RecurringEvent event : due) {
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

        if (!due.isEmpty()) {
            log.info("Processed {} recurring event(s)", due.size());
        }
    }

    private RecurringEvent requireOwned(Long userId, Long id) {
        return repository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new UnauthorizedException("Access denied to recurring event"));
    }
}
