package com.selvora.presentation.api;

import com.selvora.application.recurring.RecurringEventService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.recurring.CreateRecurringEventRequest;
import com.selvora.presentation.dto.recurring.RecurringEventResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recurring")
@RequiredArgsConstructor
public class RecurringEventController {

    private final RecurringEventService service;

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @PostMapping
    public ResponseEntity<RecurringEventResponse> create(@Valid @RequestBody CreateRecurringEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(extractUserId(), request));
    }

    @GetMapping
    public ResponseEntity<List<RecurringEventResponse>> getAll() {
        return ResponseEntity.ok(service.getAll(extractUserId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RecurringEventResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(service.get(extractUserId(), id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RecurringEventResponse> updateStatus(
            @PathVariable Long id, @RequestParam String status) {
        return ResponseEntity.ok(service.updateStatus(extractUserId(), id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(extractUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
