package com.selvora.presentation.dto.investment;

import com.selvora.domain.investment.InvestmentLot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class LotResponse {

    private Long id;
    private Long ownerId;
    private Long assetId;
    private String assetName;
    @Schema(allowableValues = {"BUY", "SELL"})
    private String lotType;
    private BigDecimal units;
    private BigDecimal costPerUnit;
    private BigDecimal totalCost;
    private LocalDate acquisitionDate;
    private Long transactionId;
    private String notes;
    private LocalDateTime createdAt;

    public static LotResponse from(InvestmentLot lot) {
        return LotResponse.builder()
                .id(lot.getId())
                .ownerId(lot.getOwnerId())
                .assetId(lot.getAsset().getId())
                .assetName(lot.getAsset().getName())
                .lotType(lot.getLotType().name())
                .units(lot.getUnits())
                .costPerUnit(lot.getCostPerUnit())
                .totalCost(lot.getUnits().multiply(lot.getCostPerUnit()))
                .acquisitionDate(lot.getAcquisitionDate())
                .transactionId(lot.getTransactionId())
                .notes(lot.getNotes())
                .createdAt(lot.getCreatedAt())
                .build();
    }
}
