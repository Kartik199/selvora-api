package com.selvora.presentation.dto.analytics;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class NetWorthResponse {

    private BigDecimal liquidAssets;
    private BigDecimal investmentValue;
    private BigDecimal totalAssets;
    private BigDecimal totalLiabilities;
    private BigDecimal netWorth;
    private List<AllocationItem> assetAllocation;

    @Data
    @Builder
    public static class AllocationItem {
        private String label;
        private BigDecimal value;
        private BigDecimal percent;
    }
}
