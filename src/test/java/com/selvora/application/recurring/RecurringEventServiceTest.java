package com.selvora.application.recurring;

import com.selvora.domain.recurring.RecurringEvent;
import com.selvora.domain.recurring.RecurringEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecurringEventServiceTest {

    @Mock private RecurringEventRepository repository;
    @Mock private RecurringEventProcessor recurringEventProcessor;

    @InjectMocks
    private RecurringEventService service;

    private RecurringEvent dueEvent(Long id) {
        return RecurringEvent.builder().id(id).ownerId(1L).status(RecurringEvent.EventStatus.ACTIVE)
                .nextDueDate(LocalDate.now()).build();
    }

    @Test
    void advanceDueDates_middleEventThrows_stillProcessesRemainingEvents() {
        when(repository.findByStatusAndNextDueDateLessThanEqual(eq(RecurringEvent.EventStatus.ACTIVE), any()))
                .thenReturn(List.of(dueEvent(1L), dueEvent(2L), dueEvent(3L)));
        lenient().doThrow(new RuntimeException("simulated failure"))
                .when(recurringEventProcessor).processOne(eq(2L), any());

        assertDoesNotThrow(() -> service.advanceDueDates());

        verify(recurringEventProcessor).processOne(eq(1L), any());
        verify(recurringEventProcessor).processOne(eq(2L), any());
        verify(recurringEventProcessor).processOne(eq(3L), any());
    }

    @Test
    void advanceDueDates_noDueEvents_doesNotCallProcessor() {
        when(repository.findByStatusAndNextDueDateLessThanEqual(eq(RecurringEvent.EventStatus.ACTIVE), any()))
                .thenReturn(List.of());

        service.advanceDueDates();

        verifyNoInteractions(recurringEventProcessor);
    }

    @Test
    void advanceDueDates_allEventsFail_doesNotPropagate() {
        when(repository.findByStatusAndNextDueDateLessThanEqual(eq(RecurringEvent.EventStatus.ACTIVE), any()))
                .thenReturn(List.of(dueEvent(1L), dueEvent(2L)));
        doThrow(new RuntimeException("fail 1")).when(recurringEventProcessor).processOne(eq(1L), any());
        doThrow(new RuntimeException("fail 2")).when(recurringEventProcessor).processOne(eq(2L), any());

        assertDoesNotThrow(() -> service.advanceDueDates());

        verify(recurringEventProcessor).processOne(eq(1L), any());
        verify(recurringEventProcessor).processOne(eq(2L), any());
    }
}
