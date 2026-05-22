package com.selvora.presentation.dto.goal;

import com.selvora.domain.goal.Goal;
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
    private String category;
    private BigDecimal targetAmount;
    private LocalDate targetDate;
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
                .category(goal.getCategory().name())
                .targetAmount(goal.getTargetAmount())
                .targetDate(goal.getTargetDate())
                .status(goal.getStatus().name())
                .description(goal.getDescription())
                .createdAt(goal.getCreatedAt())
                .build();
    }
}
