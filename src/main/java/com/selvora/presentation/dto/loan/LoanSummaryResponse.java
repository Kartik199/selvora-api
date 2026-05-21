package com.selvora.presentation.dto.loan;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class LoanSummaryResponse {

    private Long loanId;
    private String loanName;
    private BigDecimal originalPrincipal;
    private BigDecimal emiAmount;
    private Integer totalInstallments;
    private Integer paidInstallments;
    private Integer pendingInstallments;
    private BigDecimal totalAmountPaid;
    private BigDecimal totalInterestPaid;
    private BigDecimal totalPrincipalPaid;
    private BigDecimal outstandingPrincipal;
    private BigDecimal totalInterestPayable;
    private BigDecimal totalAmountPayable;
}
