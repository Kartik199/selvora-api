package com.selvora.application.recurring;

import com.selvora.application.outbox.OutboxEventPublisher;
import com.selvora.domain.recurring.RecurringEvent;
import com.selvora.domain.recurring.RecurringEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecurringEventProcessorTest {

    @Mock private RecurringEventRepository repository;
    @Mock private OutboxEventPublisher outboxEventPublisher;

    @InjectMocks
    private RecurringEventProcessor processor;

    private RecurringEvent activeEvent(LocalDate nextDueDate, LocalDate endDate) {
        return RecurringEvent.builder()
                .id(1L).ownerId(10L).name("Netflix").eventType(RecurringEvent.EventType.SUBSCRIPTION)
                .amount(new BigDecimal("499")).frequency(RecurringEvent.Frequency.MONTHLY)
                .nextDueDate(nextDueDate).endDate(endDate).status(RecurringEvent.EventStatus.ACTIVE)
                .build();
    }

    @Test
    void processOne_pastEndDate_marksCompletedWithoutPublishing() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        RecurringEvent event = activeEvent(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 15));
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(repository.save(any(RecurringEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        processor.processOne(1L, today);

        ArgumentCaptor<RecurringEvent> saved = ArgumentCaptor.forClass(RecurringEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(RecurringEvent.EventStatus.COMPLETED, saved.getValue().getStatus());
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void processOne_notPastEndDate_publishesAndAdvancesDueDate() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        RecurringEvent event = activeEvent(LocalDate.of(2026, 6, 1), null);
        when(repository.findById(1L)).thenReturn(Optional.of(event));
        when(repository.save(any(RecurringEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        processor.processOne(1L, today);

        ArgumentCaptor<RecurringEvent> saved = ArgumentCaptor.forClass(RecurringEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(RecurringEvent.EventStatus.ACTIVE, saved.getValue().getStatus());
        assertEquals(LocalDate.of(2026, 7, 1), saved.getValue().getNextDueDate());
        verify(outboxEventPublisher).publish(eq(10L), eq("RECURRING"), eq(1L), eq("RECURRING_DUE"), anyMap());
    }

    @Test
    void processOne_eventNotFound_throwsRatherThanSilentlyNoOp() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(java.util.NoSuchElementException.class,
                () -> processor.processOne(999L, LocalDate.now()));
        verify(repository, never()).save(any());
    }
}
