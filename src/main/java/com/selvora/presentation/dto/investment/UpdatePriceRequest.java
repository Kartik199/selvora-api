package com.selvora.presentation.dto.investment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class UpdatePriceRequest {

    @NotNull
    private Long assetId;

    @NotNull
    private LocalDate priceDate;

    @NotNull
    @Positive
    private BigDecimal price;
}
