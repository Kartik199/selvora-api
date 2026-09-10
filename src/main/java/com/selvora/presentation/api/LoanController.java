package com.selvora.presentation.api;

import com.selvora.application.loan.LoanService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.loan.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Loans", description = "Loan creation, amortization schedules, payments, and closure")
public class LoanController {

    private final LoanService loanService;

    @Operation(summary = "Create loan", description = "Creates a loan and generates its full amortization schedule (reducing-balance EMI) up front.")
    @PostMapping
    public ResponseEntity<LoanResponse> createLoan(@CurrentUserId Long userId, @Valid @RequestBody CreateLoanRequest request) {
        LoanResponse loan = loanService.createLoan(userId, request);
        log.info("Created loan {} for user {}", loan.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(loan);
    }

    @Operation(summary = "List loans")
    @GetMapping
    public ResponseEntity<List<LoanResponse>> getLoans(@CurrentUserId Long userId) {
        return ResponseEntity.ok(loanService.getLoans(userId));
    }

    @Operation(summary = "Get loan", description = "Returns a loan with its full amortization schedule.")
    @GetMapping("/{loanId}")
    public ResponseEntity<LoanResponse> getLoan(@CurrentUserId Long userId, @PathVariable Long loanId) {
        return ResponseEntity.ok(loanService.getLoan(userId, loanId));
    }

    @Operation(summary = "Get amortization schedule")
    @GetMapping("/{loanId}/schedule")
    public ResponseEntity<List<LoanScheduleResponse>> getSchedule(@CurrentUserId Long userId, @PathVariable Long loanId) {
        return ResponseEntity.ok(loanService.getSchedule(userId, loanId));
    }

    @Operation(summary = "Record a payment", description = "Marks one installment as paid. Rejects an already-paid or unknown installment number.")
    @PostMapping("/{loanId}/payments")
    public ResponseEntity<LoanScheduleResponse> recordPayment(
            @CurrentUserId Long userId,
            @PathVariable Long loanId,
            @Valid @RequestBody RecordPaymentRequest request) {
        LoanScheduleResponse result = loanService.recordPayment(userId, loanId, request);
        log.info("Payment recorded: loan {} installment {} by user {}", loanId, request.getInstallmentNumber(), userId);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get loan summary", description = "Returns paid/pending installment counts and totals (amount paid, interest paid, outstanding principal).")
    @GetMapping("/{loanId}/summary")
    public ResponseEntity<LoanSummaryResponse> getLoanSummary(@CurrentUserId Long userId, @PathVariable Long loanId) {
        return ResponseEntity.ok(loanService.getLoanSummary(userId, loanId));
    }

    @Operation(summary = "Close loan", description = "Marks a loan closed and returns its updated state — consistent with the other PATCH status-transition endpoints, which also return the updated resource rather than 204.")
    @PatchMapping("/{loanId}/close")
    public ResponseEntity<LoanResponse> closeLoan(@CurrentUserId Long userId, @PathVariable Long loanId) {
        LoanResponse response = loanService.closeLoan(userId, loanId);
        log.info("Loan {} closed by user {}", loanId, userId);
        return ResponseEntity.ok(response);
    }
}
