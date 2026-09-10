package com.selvora.presentation.dto.investment;

import com.selvora.domain.investment.Asset;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AssetResponse {

    private Long id;
    private Long ownerId;
    private String name;
    private String symbol;
    private String isin;
    @Schema(allowableValues = {"MUTUAL_FUND", "EQUITY", "ETF", "GOLD", "FIXED_DEPOSIT", "RECURRING_DEPOSIT", "NPS", "GOVERNMENT_SCHEME"})
    private String type;
    private String mfSchemeCode;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AssetResponse from(Asset asset) {
        return AssetResponse.builder()
                .id(asset.getId())
                .ownerId(asset.getOwnerId())
                .name(asset.getName())
                .symbol(asset.getSymbol())
                .isin(asset.getIsin())
                .type(asset.getType().name())
                .mfSchemeCode(asset.getMfSchemeCode())
                .description(asset.getDescription())
                .createdAt(asset.getCreatedAt())
                .updatedAt(asset.getUpdatedAt())
                .build();
    }
}
