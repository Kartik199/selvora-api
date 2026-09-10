package com.selvora.application.outbox;

import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPoller {

    private final OutboxEventRepository repository;
    private final OutboxEventProcessor eventProcessor;

    @Scheduled(fixedDelay = 60000) // every minute
    public void processPendingEvents() {
        List<OutboxEvent> pending = repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING);
        if (pending.isEmpty()) return;

        log.info("Processing {} outbox event(s)", pending.size());

        for (OutboxEvent event : pending) {
            try {
                eventProcessor.processOne(event.getId());
            } catch (Exception e) {
                // processOne already records FAILED status for handled errors; this catches
                // anything that escaped its own transaction (e.g. the commit itself failing)
                // so it can never abort processing of the remaining events in this batch.
                log.error("Outbox event {} could not be processed this cycle: {}", event.getId(), e.getMessage());
            }
        }
    }
}
