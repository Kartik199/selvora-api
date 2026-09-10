package com.selvora.presentation.dto.goal;

import com.selvora.domain.goal.GoalAssetLink;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class GoalLinkResponse {

    private Long id;
    @Schema(allowableValues = {"ASSET", "ACCOUNT"})
    private String linkedType;
    private Long linkedId;
    private String linkedName;
    private BigDecimal currentValue;
    private String notes;
    private LocalDateTime createdAt;

    public static GoalLinkResponse from(GoalAssetLink link, String linkedName, BigDecimal currentValue) {
        return GoalLinkResponse.builder()
                .id(link.getId())
                .linkedType(link.getLinkedType().name())
                .linkedId(link.getLinkedId())
                .linkedName(linkedName)
                .currentValue(currentValue)
                .notes(link.getNotes())
                .createdAt(link.getCreatedAt())
                .build();
    }
}
