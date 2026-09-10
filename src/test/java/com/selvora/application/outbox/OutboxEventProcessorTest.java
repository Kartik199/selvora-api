package com.selvora.application.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxEventProcessorTest {

    @Mock private OutboxEventRepository repository;
    @Mock private EmailNotificationService emailService;

    private OutboxEventProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new OutboxEventProcessor(repository, emailService, new ObjectMapper());
    }

    private OutboxEvent pendingEvent(Long id, String eventType, String payload) {
        return OutboxEvent.builder()
                .id(id)
                .ownerId(1L)
                .aggregateType("LOAN")
                .aggregateId(1L)
                .eventType(eventType)
                .payload(payload)
                .status(OutboxEvent.OutboxStatus.PENDING)
                .build();
    }

    @Test
    void processOne_success_marksEventProcessedAndSendsEmail() {
        OutboxEvent event = pendingEvent(1L, "EMI_PAID",
                "{\"loanName\":\"Car Loan\",\"paidAmount\":14572,\"installmentNumber\":1,\"outstandingPrincipal\":885428}");
        when(repository.findById(1L)).thenReturn(Optional.of(event));

        processor.processOne(1L, "user@selvora.in");

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.PROCESSED, saved.getValue().getStatus());
        assertNotNull(saved.getValue().getProcessedAt());
        assertNull(saved.getValue().getErrorMessage());
        verify(emailService).send(eq("user@selvora.in"), anyString(), anyString());
    }

    @Test
    void processOne_malformedPayload_marksEventFailedWithoutThrowing() {
        OutboxEvent event = pendingEvent(2L, "EMI_PAID", "{ not valid json");
        when(repository.findById(2L)).thenReturn(Optional.of(event));

        assertDoesNotThrow(() -> processor.processOne(2L, "user@selvora.in"));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.FAILED, saved.getValue().getStatus());
        assertNotNull(saved.getValue().getErrorMessage());
        assertNotNull(saved.getValue().getProcessedAt());
        verifyNoInteractions(emailService);
    }

    @Test
    void processOne_emailSendFailure_marksEventFailedRatherThanPropagating() {
        OutboxEvent event = pendingEvent(3L, "EMI_PAID",
                "{\"loanName\":\"Car Loan\",\"paidAmount\":14572,\"installmentNumber\":1,\"outstandingPrincipal\":885428}");
        when(repository.findById(3L)).thenReturn(Optional.of(event));
        doThrow(new RuntimeException("SMTP unreachable"))
                .when(emailService).send(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> processor.processOne(3L, "user@selvora.in"));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.FAILED, saved.getValue().getStatus());
        assertEquals("SMTP unreachable", saved.getValue().getErrorMessage());
    }

    @Test
    void processOne_noOwnerEmailResolved_stillMarksProcessedWithoutSendingEmail() {
        // ownerEmail is null when OutboxPoller's batch lookup found no matching user —
        // same situation the old per-event findById().isEmpty() path used to cover.
        OutboxEvent event = pendingEvent(4L, "EMI_PAID",
                "{\"loanName\":\"Car Loan\",\"paidAmount\":14572,\"installmentNumber\":1,\"outstandingPrincipal\":885428}");
        when(repository.findById(4L)).thenReturn(Optional.of(event));

        processor.processOne(4L, null);

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.PROCESSED, saved.getValue().getStatus());
        verifyNoInteractions(emailService);
    }

    @Test
    void processOne_eventNotFound_throwsRatherThanSilentlyNoOp() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(java.util.NoSuchElementException.class, () -> processor.processOne(999L, "user@selvora.in"));
        verify(repository, never()).save(any());
    }
}
