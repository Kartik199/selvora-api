package com.selvora.application.recurring;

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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecurringEventService {

    private final RecurringEventRepository repository;
    private final RecurringEventProcessor recurringEventProcessor;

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

    // Runs daily at 8 AM — advances nextDueDate for events that have passed.
    // Not transactional itself: each event is processed independently via
    // RecurringEventProcessor (its own REQUIRES_NEW transaction), so one event's failure
    // can't roll back an already-processed sibling or abort the rest of the batch.
    @Scheduled(cron = "0 0 8 * * *")
    public void advanceDueDates() {
        LocalDate today = LocalDate.now();
        List<RecurringEvent> due = repository.findByStatusAndNextDueDateLessThanEqual(
                RecurringEvent.EventStatus.ACTIVE, today);
        if (due.isEmpty()) return;

        for (RecurringEvent event : due) {
            try {
                recurringEventProcessor.processOne(event.getId(), today);
            } catch (Exception e) {
                log.error("Recurring event {} could not be processed this cycle: {}", event.getId(), e.getMessage());
            }
        }

        log.info("Processed {} recurring event(s)", due.size());
    }

    private RecurringEvent requireOwned(Long userId, Long id) {
        return repository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new UnauthorizedException("Access denied to recurring event"));
    }
}
