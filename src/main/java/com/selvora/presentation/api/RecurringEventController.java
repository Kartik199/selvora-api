package com.selvora.presentation.api;

import com.selvora.application.recurring.RecurringEventService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.recurring.CreateRecurringEventRequest;
import com.selvora.presentation.dto.recurring.RecurringEventResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recurring")
@RequiredArgsConstructor
@Tag(name = "Recurring Events", description = "SIP/EMI/premium reminders that auto-advance on their due date")
public class RecurringEventController {

    private final RecurringEventService service;

    @Operation(summary = "Create recurring event")
    @PostMapping
    public ResponseEntity<RecurringEventResponse> create(@CurrentUserId Long userId, @Valid @RequestBody CreateRecurringEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(userId, request));
    }

    @Operation(summary = "List recurring events", description = "Returns all events sorted by next due date.")
    @GetMapping
    public ResponseEntity<List<RecurringEventResponse>> getAll(@CurrentUserId Long userId) {
        return ResponseEntity.ok(service.getAll(userId));
    }

    @Operation(summary = "Get recurring event")
    @GetMapping("/{id}")
    public ResponseEntity<RecurringEventResponse> get(@CurrentUserId Long userId, @PathVariable Long id) {
        return ResponseEntity.ok(service.get(userId, id));
    }

    @Operation(summary = "Update status")
    @PatchMapping("/{id}/status")
    public ResponseEntity<RecurringEventResponse> updateStatus(
            @CurrentUserId Long userId,
            @PathVariable Long id,
            @Parameter(schema = @Schema(allowableValues = {"ACTIVE", "PAUSED", "COMPLETED"}))
            @RequestParam String status) {
        return ResponseEntity.ok(service.updateStatus(userId, id, status));
    }

    @Operation(summary = "Delete recurring event")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUserId Long userId, @PathVariable Long id) {
        service.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
