package com.selvora.presentation.dto.recurring;

import com.selvora.domain.recurring.RecurringEvent;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class RecurringEventResponse {

    private Long id;
    private String name;
    private String eventType;
    private BigDecimal amount;
    private String frequency;
    private LocalDate nextDueDate;
    private LocalDate endDate;
    private Long accountId;
    private Long loanId;
    private Long assetId;
    private String status;
    private String notes;
    private LocalDateTime createdAt;

    public static RecurringEventResponse from(RecurringEvent e) {
        return RecurringEventResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .eventType(e.getEventType().name())
                .amount(e.getAmount())
                .frequency(e.getFrequency().name())
                .nextDueDate(e.getNextDueDate())
                .endDate(e.getEndDate())
                .accountId(e.getAccountId())
                .loanId(e.getLoanId())
                .assetId(e.getAssetId())
                .status(e.getStatus().name())
                .notes(e.getNotes())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
