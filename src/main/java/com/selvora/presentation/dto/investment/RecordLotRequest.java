package com.selvora.presentation.dto.investment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RecordLotRequest {

    @NotNull
    private Long assetId;

    @NotNull
    @Pattern(regexp = "BUY|SELL", message = "lotType must be BUY or SELL")
    private String lotType;

    @NotNull
    @Positive
    private BigDecimal units;

    @NotNull
    @Positive
    private BigDecimal costPerUnit;

    @NotNull
    private LocalDate acquisitionDate;

    private Long transactionId;

    private String notes;
}
