package com.selvora.application.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxEventPublisherTest {

    @Mock private OutboxEventRepository repository;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks
    private OutboxEventPublisher publisher;

    @Test
    void publish_success_savesPendingEventWithSerializedPayload() throws JsonProcessingException {
        when(objectMapper.writeValueAsString(anyMap())).thenReturn("{\"amount\":100}");
        when(repository.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        publisher.publish(1L, "LOAN", 10L, "EMI_PAID", Map.of("amount", 100));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.PENDING, saved.getValue().getStatus());
        assertEquals("{\"amount\":100}", saved.getValue().getPayload());
        assertNull(saved.getValue().getErrorMessage());
    }

    @Test
    void publish_serializationFailure_stillSavesAFailedRowRatherThanSilentlyDropping() throws JsonProcessingException {
        when(objectMapper.writeValueAsString(anyMap())).thenThrow(new JsonProcessingException("boom") {});
        when(repository.save(any(OutboxEvent.class))).thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> publisher.publish(1L, "LOAN", 10L, "EMI_PAID", Map.of("amount", 100)));

        ArgumentCaptor<OutboxEvent> saved = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(saved.capture());
        assertEquals(OutboxEvent.OutboxStatus.FAILED, saved.getValue().getStatus());
        assertNotNull(saved.getValue().getPayload());
        assertNotNull(saved.getValue().getErrorMessage());
        assertTrue(saved.getValue().getErrorMessage().contains("boom"));
    }
}
