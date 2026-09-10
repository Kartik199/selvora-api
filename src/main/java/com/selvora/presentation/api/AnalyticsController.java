package com.selvora.presentation.api;

import com.selvora.application.analytics.AnalyticsService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.analytics.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Cross-module reporting: enhanced net worth, cash flow, loan balance curves")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @Operation(summary = "Get enhanced net worth", description = "Net worth including investment holdings, plus asset allocation breakdown (unlike /api/v1/ledger/net-worth, which is ledger-only).")
    @GetMapping("/net-worth")
    public ResponseEntity<NetWorthResponse> getNetWorth(@CurrentUserId Long userId) {
        return ResponseEntity.ok(analyticsService.getEnhancedNetWorth(userId));
    }

    @Operation(summary = "Get cash flow", description = "Income vs. expense breakdown by account sub-type for a date range.")
    @GetMapping("/cash-flow")
    public ResponseEntity<CashFlowResponse> getCashFlow(
            @CurrentUserId Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.getCashFlow(userId, from, to));
    }

    @Operation(summary = "Get loan balance curves", description = "Returns the outstanding-balance curve over time for every active loan.")
    @GetMapping("/loan-balances")
    public ResponseEntity<List<LoanBalanceResponse>> getLoanBalances(@CurrentUserId Long userId) {
        return ResponseEntity.ok(analyticsService.getLoanBalances(userId));
    }
}
