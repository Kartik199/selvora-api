package com.selvora.presentation.dto.loan;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateLoanRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String loanType;

    @NotNull
    @Positive
    private BigDecimal principal;

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    private BigDecimal interestRate;

    @NotNull
    @Min(1)
    @Max(600)
    private Integer tenureMonths;

    @NotNull
    private LocalDate startDate;

    private Long accountId;

    private String lender;

    private String notes;
}
