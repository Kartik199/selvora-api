package com.selvora.presentation.dto.analytics;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CashFlowResponse {

    private String periodStart;
    private String periodEnd;
    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netCashFlow;
    private List<CategoryBreakdown> incomeBreakdown;
    private List<CategoryBreakdown> expenseBreakdown;

    @Data
    @Builder
    public static class CategoryBreakdown {
        private String subType;
        private BigDecimal amount;
    }
}
