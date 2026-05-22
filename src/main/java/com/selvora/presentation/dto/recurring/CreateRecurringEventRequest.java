package com.selvora.presentation.dto.recurring;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateRecurringEventRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String eventType;

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotBlank
    private String frequency;

    @NotNull
    private LocalDate nextDueDate;

    private LocalDate endDate;
    private Long accountId;
    private Long loanId;
    private Long assetId;
    private String notes;
}
