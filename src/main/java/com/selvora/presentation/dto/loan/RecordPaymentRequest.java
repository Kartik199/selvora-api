package com.selvora.presentation.dto.loan;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RecordPaymentRequest {

    @NotNull
    @Positive
    private Integer installmentNumber;

    @NotNull
    private LocalDate paidDate;

    @NotNull
    @Positive
    private BigDecimal paidAmount;

    private Long transactionId;
}
