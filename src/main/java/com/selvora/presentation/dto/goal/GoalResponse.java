package com.selvora.presentation.dto.goal;

import com.selvora.domain.goal.Goal;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class GoalResponse {

    private Long id;
    private String name;
    @Schema(description = "Free-form — predefined suggestions plus any custom category the user has already used (see GET /api/v1/goals/categories); not a fixed enum")
    private String category;
    private BigDecimal targetAmount;
    private LocalDate targetDate;
    @Schema(allowableValues = {"IN_PROGRESS", "ACHIEVED", "ABANDONED"})
    private String status;
    private String description;
    private LocalDateTime createdAt;

    private BigDecimal currentValue;
    private BigDecimal progressPercent;
    private List<GoalLinkResponse> links;

    public static GoalResponse from(Goal goal) {
        return GoalResponse.builder()
                .id(goal.getId())
                .name(goal.getName())
                .category(goal.getCategory())
                .targetAmount(goal.getTargetAmount())
                .targetDate(goal.getTargetDate())
                .status(goal.getStatus().name())
                .description(goal.getDescription())
                .createdAt(goal.getCreatedAt())
                .build();
    }
}
