package com.selvora.presentation.api;

import com.selvora.application.loan.LoanService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.loan.*;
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
@RequestMapping("/api/v1/loans")
@Slf4j
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @PostMapping
    public ResponseEntity<LoanResponse> createLoan(@Valid @RequestBody CreateLoanRequest request) {
        Long userId = extractUserId();
        LoanResponse loan = loanService.createLoan(userId, request);
        log.info("Created loan {} for user {}", loan.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(loan);
    }

    @GetMapping
    public ResponseEntity<List<LoanResponse>> getLoans() {
        Long userId = extractUserId();
        return ResponseEntity.ok(loanService.getLoans(userId));
    }

    @GetMapping("/{loanId}")
    public ResponseEntity<LoanResponse> getLoan(@PathVariable Long loanId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(loanService.getLoan(userId, loanId));
    }

    @GetMapping("/{loanId}/schedule")
    public ResponseEntity<List<LoanScheduleResponse>> getSchedule(@PathVariable Long loanId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(loanService.getSchedule(userId, loanId));
    }

    @PostMapping("/{loanId}/payments")
    public ResponseEntity<LoanScheduleResponse> recordPayment(
            @PathVariable Long loanId,
            @Valid @RequestBody RecordPaymentRequest request) {
        Long userId = extractUserId();
        LoanScheduleResponse result = loanService.recordPayment(userId, loanId, request);
        log.info("Payment recorded: loan {} installment {} by user {}", loanId, request.getInstallmentNumber(), userId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{loanId}/summary")
    public ResponseEntity<LoanSummaryResponse> getLoanSummary(@PathVariable Long loanId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(loanService.getLoanSummary(userId, loanId));
    }

    @PatchMapping("/{loanId}/close")
    public ResponseEntity<Void> closeLoan(@PathVariable Long loanId) {
        Long userId = extractUserId();
        loanService.closeLoan(userId, loanId);
        log.info("Loan {} closed by user {}", loanId, userId);
        return ResponseEntity.noContent().build();
    }
}
