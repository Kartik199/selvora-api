package com.selvora.presentation.dto.investment;

import com.selvora.domain.investment.Asset;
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
