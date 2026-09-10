package com.selvora.presentation.dto.analytics;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class LoanBalanceResponse {

    private Long loanId;
    private String loanName;
    private BigDecimal originalPrincipal;
    private List<BalancePoint> balanceCurve;

    @Data
    @Builder
    public static class BalancePoint {
        private LocalDate date;
        private BigDecimal openingBalance;
        private BigDecimal principalPaid;
        private BigDecimal interestPaid;
        @Schema(allowableValues = {"PENDING", "PAID", "OVERDUE"})
        private String status;
    }
}
