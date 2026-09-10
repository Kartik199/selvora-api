package com.selvora.presentation.dto.recurring;

import com.selvora.domain.recurring.RecurringEvent;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @Schema(allowableValues = {"SIP", "EMI", "INSURANCE_PREMIUM", "RECURRING_DEPOSIT", "SUBSCRIPTION", "OTHER"})
    private String eventType;
    private BigDecimal amount;
    @Schema(allowableValues = {"DAILY", "WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY"})
    private String frequency;
    private LocalDate nextDueDate;
    private LocalDate endDate;
    private Long accountId;
    private Long loanId;
    private Long assetId;
    @Schema(allowableValues = {"ACTIVE", "PAUSED", "COMPLETED"})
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
