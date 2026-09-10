package com.selvora.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EntryRequest {

    @NotNull(message = "Entry account ID is required")
    private Long accountId;

    @NotBlank(message = "Entry type is required")
    @Pattern(regexp = "DEBIT|CREDIT", message = "Entry type must be DEBIT or CREDIT")
    @Schema(allowableValues = {"DEBIT", "CREDIT"})
    private String type;

    @NotNull(message = "Entry amount is required")
    @Positive(message = "Entry amount must be greater than zero")
    private BigDecimal amount;

    private String description;
    private String referenceType;
    private Long referenceId;
    private BigDecimal unitPrice;
    private BigDecimal quantity;
}
