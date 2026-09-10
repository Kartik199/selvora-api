package com.selvora.application.outbox;

import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import com.selvora.domain.user.User;
import com.selvora.infrastructure.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

    private final OutboxEventRepository repository;
    private final OutboxEventProcessor eventProcessor;
    private final UserRepository userRepository;

    @Scheduled(fixedDelay = 60000) // every minute
    public void processPendingEvents() {
        List<OutboxEvent> pending = repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING);
        if (pending.isEmpty()) return;

        log.info("Processing {} outbox event(s)", pending.size());

        // Resolve every owner's email in one batched query up front, instead of one
        // findById per event inside processOne() — that per-event method deliberately runs
        // in its own transaction for isolation, so batching has to happen here instead.
        List<Long> ownerIds = pending.stream().map(OutboxEvent::getOwnerId).distinct().collect(Collectors.toList());
        Map<Long, String> emailsByOwnerId = userRepository.findAllById(ownerIds).stream()
                .collect(Collectors.toMap(User::getId, User::getEmail));

        for (OutboxEvent event : pending) {
            try {
                eventProcessor.processOne(event.getId(), emailsByOwnerId.get(event.getOwnerId()));
            } catch (Exception e) {
                // processOne already records FAILED status for handled errors; this catches
                // anything that escaped its own transaction (e.g. the commit itself failing)
                // so it can never abort processing of the remaining events in this batch.
                log.error("Outbox event {} could not be processed this cycle: {}", event.getId(), e.getMessage());
            }
        }
    }
}
