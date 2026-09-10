package com.selvora.presentation.api;

import com.selvora.application.goal.GoalService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.goal.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/goals")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Goals", description = "Savings goals linked to ledger accounts or investment assets, with live progress")
public class GoalController {

    private final GoalService goalService;

    @Operation(summary = "List categories", description = "Returns predefined categories plus any custom categories this user has already used.")
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories(@CurrentUserId Long userId) {
        return ResponseEntity.ok(goalService.getCategories(userId));
    }

    @Operation(summary = "Create goal")
    @PostMapping
    public ResponseEntity<GoalResponse> createGoal(@CurrentUserId Long userId, @Valid @RequestBody CreateGoalRequest request) {
        GoalResponse goal = goalService.createGoal(userId, request);
        log.info("Created goal {} for user {}", goal.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(goal);
    }

    @Operation(summary = "List goals", description = "Returns all goals with live progress computed at read time.")
    @GetMapping
    public ResponseEntity<List<GoalResponse>> getGoals(@CurrentUserId Long userId) {
        return ResponseEntity.ok(goalService.getGoals(userId));
    }

    @Operation(summary = "Get goal", description = "Returns a goal with its linked assets/accounts and live progress.")
    @GetMapping("/{goalId}")
    public ResponseEntity<GoalResponse> getGoal(@CurrentUserId Long userId, @PathVariable Long goalId) {
        return ResponseEntity.ok(goalService.getGoal(userId, goalId));
    }

    @Operation(summary = "Link an asset or account", description = "Links an investment asset or ledger account to a goal; its current value counts toward the goal's progress.")
    @PostMapping("/{goalId}/links")
    public ResponseEntity<GoalLinkResponse> addLink(
            @CurrentUserId Long userId,
            @PathVariable Long goalId,
            @Valid @RequestBody LinkAssetRequest request) {
        GoalLinkResponse link = goalService.addLink(userId, goalId, request);
        log.info("Linked {} {} to goal {} for user {}", request.getLinkedType(), request.getLinkedId(), goalId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(link);
    }

    @Operation(summary = "Remove a link")
    @DeleteMapping("/{goalId}/links/{linkId}")
    public ResponseEntity<Void> removeLink(@CurrentUserId Long userId, @PathVariable Long goalId, @PathVariable Long linkId) {
        goalService.removeLink(userId, goalId, linkId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Update goal status")
    @PatchMapping("/{goalId}/status")
    public ResponseEntity<GoalResponse> updateStatus(
            @CurrentUserId Long userId,
            @PathVariable Long goalId,
            @Parameter(schema = @Schema(allowableValues = {"IN_PROGRESS", "ACHIEVED", "ABANDONED"}))
            @RequestParam String status) {
        return ResponseEntity.ok(goalService.updateStatus(userId, goalId, status));
    }
}
