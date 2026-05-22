package com.selvora.presentation.api;

import com.selvora.application.goal.GoalService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.goal.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/goals")
@Slf4j
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        Long userId = extractUserId();
        return ResponseEntity.ok(goalService.getCategories(userId));
    }

    @PostMapping
    public ResponseEntity<GoalResponse> createGoal(@Valid @RequestBody CreateGoalRequest request) {
        Long userId = extractUserId();
        GoalResponse goal = goalService.createGoal(userId, request);
        log.info("Created goal {} for user {}", goal.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(goal);
    }

    @GetMapping
    public ResponseEntity<List<GoalResponse>> getGoals() {
        Long userId = extractUserId();
        return ResponseEntity.ok(goalService.getGoals(userId));
    }

    @GetMapping("/{goalId}")
    public ResponseEntity<GoalResponse> getGoal(@PathVariable Long goalId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(goalService.getGoal(userId, goalId));
    }

    @PostMapping("/{goalId}/links")
    public ResponseEntity<GoalLinkResponse> addLink(
            @PathVariable Long goalId,
            @Valid @RequestBody LinkAssetRequest request) {
        Long userId = extractUserId();
        GoalLinkResponse link = goalService.addLink(userId, goalId, request);
        log.info("Linked {} {} to goal {} for user {}", request.getLinkedType(), request.getLinkedId(), goalId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(link);
    }

    @DeleteMapping("/{goalId}/links/{linkId}")
    public ResponseEntity<Void> removeLink(@PathVariable Long goalId, @PathVariable Long linkId) {
        Long userId = extractUserId();
        goalService.removeLink(userId, goalId, linkId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{goalId}/status")
    public ResponseEntity<GoalResponse> updateStatus(
            @PathVariable Long goalId,
            @RequestParam String status) {
        Long userId = extractUserId();
        return ResponseEntity.ok(goalService.updateStatus(userId, goalId, status));
    }
}
