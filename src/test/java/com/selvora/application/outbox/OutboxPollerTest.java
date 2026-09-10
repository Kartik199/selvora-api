package com.selvora.application.outbox;

import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import com.selvora.domain.user.User;
import com.selvora.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPollerTest {

    @Mock private OutboxEventRepository repository;
    @Mock private OutboxEventProcessor eventProcessor;
    @Mock private UserRepository userRepository;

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
        when(userRepository.findAllById(anyList())).thenReturn(List.of(
                User.builder().id(1L).email("user@selvora.in").build()));
        lenient().doThrow(new RuntimeException("simulated failure"))
                .when(eventProcessor).processOne(eq(2L), anyString());

        assertDoesNotThrow(() -> outboxPoller.processPendingEvents());

        // Every event was attempted independently — event 2's failure did not
        // stop the loop or prevent event 3 (or event 1) from being processed.
        verify(eventProcessor).processOne(1L, "user@selvora.in");
        verify(eventProcessor).processOne(2L, "user@selvora.in");
        verify(eventProcessor).processOne(3L, "user@selvora.in");
    }

    @Test
    void processPendingEvents_resolvesOwnerEmailsInOneBatchedCall_notPerEvent() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of(event(1L), event(2L), event(3L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(
                User.builder().id(1L).email("user@selvora.in").build()));

        outboxPoller.processPendingEvents();

        // All 3 events share ownerId 1L — exactly one batched lookup, not three.
        verify(userRepository, times(1)).findAllById(anyList());
    }

    @Test
    void processPendingEvents_noPendingEvents_doesNotCallProcessorOrResolveUsers() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of());

        outboxPoller.processPendingEvents();

        verifyNoInteractions(eventProcessor);
        verifyNoInteractions(userRepository);
    }

    @Test
    void processPendingEvents_allEventsFail_doesNotPropagate() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of(event(1L), event(2L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of(
                User.builder().id(1L).email("user@selvora.in").build()));
        doThrow(new RuntimeException("fail 1")).when(eventProcessor).processOne(eq(1L), anyString());
        doThrow(new RuntimeException("fail 2")).when(eventProcessor).processOne(eq(2L), anyString());

        assertDoesNotThrow(() -> outboxPoller.processPendingEvents());

        verify(eventProcessor).processOne(1L, "user@selvora.in");
        verify(eventProcessor).processOne(2L, "user@selvora.in");
    }

    @Test
    void processPendingEvents_ownerWithNoMatchingUser_passesNullEmail() {
        when(repository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING))
                .thenReturn(List.of(event(1L)));
        when(userRepository.findAllById(anyList())).thenReturn(List.of());

        outboxPoller.processPendingEvents();

        verify(eventProcessor).processOne(1L, null);
    }
}
