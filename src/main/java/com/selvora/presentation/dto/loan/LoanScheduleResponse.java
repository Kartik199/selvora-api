package com.selvora.presentation.dto.loan;

import com.selvora.domain.loan.LoanSchedule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class LoanScheduleResponse {

    private Long id;
    private Integer installmentNumber;
    private LocalDate dueDate;
    private BigDecimal emiAmount;
    private BigDecimal principalComponent;
    private BigDecimal interestComponent;
    private BigDecimal openingBalance;
    private BigDecimal closingBalance;
    @Schema(allowableValues = {"PENDING", "PAID", "OVERDUE"})
    private String status;
    private LocalDate paidDate;
    private BigDecimal paidAmount;
    private Long transactionId;

    public static LoanScheduleResponse from(LoanSchedule s) {
        return LoanScheduleResponse.builder()
                .id(s.getId())
                .installmentNumber(s.getInstallmentNumber())
                .dueDate(s.getDueDate())
                .emiAmount(s.getEmiAmount())
                .principalComponent(s.getPrincipalComponent())
                .interestComponent(s.getInterestComponent())
                .openingBalance(s.getOpeningBalance())
                .closingBalance(s.getClosingBalance())
                .status(s.getStatus().name())
                .paidDate(s.getPaidDate())
                .paidAmount(s.getPaidAmount())
                .transactionId(s.getTransactionId())
                .build();
    }
}
