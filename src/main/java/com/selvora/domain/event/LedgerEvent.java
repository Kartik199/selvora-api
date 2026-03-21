package com.selvora.domain.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public abstract class LedgerEvent {

    private String eventId;
    private Long aggregateId;
    private String aggregateType;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;

    private Long userId;

    public static String generateEventId() {
        return UUID.randomUUID().toString();
    }

    public abstract String getEventType();
}