package com.selvora.presentation.dto.investment;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class PortfolioResponse {

    private Long userId;
    private BigDecimal totalInvested;
    private BigDecimal totalCurrentValue;
    private BigDecimal totalGainLoss;
    private BigDecimal totalGainLossPercent;
    private List<HoldingResponse> holdings;

    @Data
    @Builder
    public static class HoldingResponse {
        private Long assetId;
        private String assetName;
        private String assetSymbol;
        private String assetType;
        private BigDecimal totalUnits;
        private BigDecimal averageCostPerUnit;
        private BigDecimal totalInvested;
        private BigDecimal currentPrice;
        private LocalDate currentPriceDate;
        private BigDecimal currentValue;
        private BigDecimal gainLoss;
        private BigDecimal gainLossPercent;
    }
}
