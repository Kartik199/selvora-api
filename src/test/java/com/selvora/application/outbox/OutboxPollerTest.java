package com.selvora.application.outbox;

import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPollerTest {

    @Mock private OutboxEventRepository repository;
    @Mock private OutboxEventProcessor eventProcessor;

    @InjectMocks
    private OutboxPoller outboxPoller;

    private OutboxEvent event(Long id) {
        return OutboxEvent.builder().id(id).ownerId(1L).aggregateType("LOAN").aggregateId(1L)
                .eventType("EMI_PAID").payload("{}").status(OutboxEvent.OutboxStatus.PENDING).build();
    }

    @Test
    void processPendingEvents_middleEventThrows_stillProcessesRemainingEvents() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of(event(1L), event(2L), event(3L)));
        lenient().doThrow(new RuntimeException("simulated failure"))
                .when(eventProcessor).processOne(2L);

        assertDoesNotThrow(() -> outboxPoller.processPendingEvents());

        // Every event was attempted independently — event 2's failure did not
        // stop the loop or prevent event 3 (or event 1) from being processed.
        verify(eventProcessor).processOne(1L);
        verify(eventProcessor).processOne(2L);
        verify(eventProcessor).processOne(3L);
    }

    @Test
    void processPendingEvents_noPendingEvents_doesNotCallProcessor() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of());

        outboxPoller.processPendingEvents();

        verifyNoInteractions(eventProcessor);
    }

    @Test
    void processPendingEvents_allEventsFail_doesNotPropagate() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of(event(1L), event(2L)));
        doThrow(new RuntimeException("fail 1")).when(eventProcessor).processOne(1L);
        doThrow(new RuntimeException("fail 2")).when(eventProcessor).processOne(2L);

        assertDoesNotThrow(() -> outboxPoller.processPendingEvents());

        verify(eventProcessor).processOne(1L);
        verify(eventProcessor).processOne(2L);
    }
}
