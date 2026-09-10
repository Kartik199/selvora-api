package com.selvora.presentation.dto.investment;

import io.swagger.v3.oas.annotations.media.Schema;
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
    @Schema(allowableValues = {"BUY", "SELL"})
    private String lotType;

    @NotNull
    @Positive
    private BigDecimal units;

    @NotNull
    @Positive
    @Schema(description = "Required for BUY (your actual purchase cost). Ignored for SELL — "
            + "the server computes the true weighted-average cost basis from your holdings instead.")
    private BigDecimal costPerUnit;

    @NotNull
    private LocalDate acquisitionDate;

    private Long transactionId;

    private String notes;
}
