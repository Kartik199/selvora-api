package com.selvora.presentation.api;

import com.selvora.application.analytics.AnalyticsService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.analytics.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @GetMapping("/net-worth")
    public ResponseEntity<NetWorthResponse> getNetWorth() {
        return ResponseEntity.ok(analyticsService.getEnhancedNetWorth(extractUserId()));
    }

    @GetMapping("/cash-flow")
    public ResponseEntity<CashFlowResponse> getCashFlow(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getCashFlow(extractUserId(), from, to));
    }

    @GetMapping("/loan-balances")
    public ResponseEntity<List<LoanBalanceResponse>> getLoanBalances() {
        return ResponseEntity.ok(analyticsService.getLoanBalances(extractUserId()));
    }
}
