package com.selvora.presentation.api;

import com.selvora.application.ledger.LedgerService;
import com.selvora.presentation.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * LedgerController
 * REST API endpoints for ledger operations
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledgerService;

    // ==================== Account Endpoints ====================

    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> createAccount(
            @RequestHeader("X-User-ID") Long userId,
            @RequestBody CreateAccountRequest request) {
        try {
            log.info("Creating account for user: {}", userId);
            AccountResponse response = ledgerService.createAccount(userId, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error creating account", e);
            throw e;
        }
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<AccountResponse>> getAccounts(
            @RequestHeader("X-User-ID") Long userId) {
        try {
            log.info("Fetching accounts for user: {}", userId);
            List<AccountResponse> accounts = ledgerService.getAccounts(userId);
            return ResponseEntity.ok(accounts);
        } catch (Exception e) {
            log.error("Error fetching accounts", e);
            throw e;
        }
    }

    @GetMapping("/accounts/{id}")
    public ResponseEntity<AccountResponse> getAccount(
            @RequestHeader("X-User-ID") Long userId,
            @PathVariable Long id) {
        try {
            log.info("Fetching account: {} for user: {}", id, userId);
            AccountResponse account = ledgerService.getAccount(userId, id);
            return ResponseEntity.ok(account);
        } catch (Exception e) {
            log.error("Error fetching account", e);
            throw e;
        }
    }

    // ==================== Transaction Endpoints ====================

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(
            @RequestHeader("X-User-ID") Long userId,
            @RequestBody CreateTransactionRequest request) {
        try {
            log.info("Creating transaction for user: {}", userId);
            TransactionResponse response = ledgerService.createTransaction(userId, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error creating transaction", e);
            throw e;
        }
    }

    @GetMapping("/transactions/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @RequestHeader("X-User-ID") Long userId,
            @PathVariable Long id) {
        try {
            log.info("Fetching transaction: {} for user: {}", id, userId);
            TransactionResponse transaction = ledgerService.getTransaction(userId, id);
            return ResponseEntity.ok(transaction);
        } catch (Exception e) {
            log.error("Error fetching transaction", e);
            throw e;
        }
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @RequestHeader("X-User-ID") Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        try {
            log.info("Fetching transactions for user: {} from {} to {}", userId, startDate, endDate);
            
            if (startDate == null) {
                startDate = LocalDate.now().minusYears(1);
            }
            if (endDate == null) {
                endDate = LocalDate.now();
            }
            
            List<TransactionResponse> transactions = ledgerService.getTransactions(userId, startDate, endDate);
            return ResponseEntity.ok(transactions);
        } catch (Exception e) {
            log.error("Error fetching transactions", e);
            throw e;
        }
    }

    @PostMapping("/transactions/{id}/post")
    public ResponseEntity<TransactionResponse> postTransaction(
            @RequestHeader("X-User-ID") Long userId,
            @PathVariable Long id) {
        try {
            log.info("Posting transaction: {} for user: {}", id, userId);
            TransactionResponse response = ledgerService.postTransaction(userId, id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error posting transaction", e);
            throw e;
        }
    }

    // ==================== Analytics Endpoints ====================

    @GetMapping("/net-worth")
    public ResponseEntity<NetWorthResponse> getNetWorth(
            @RequestHeader("X-User-ID") Long userId) {
        try {
            log.info("Calculating net worth for user: {}", userId);
            NetWorthResponse response = NetWorthResponse.builder()
                    .netWorth(ledgerService.calculateNetWorth(userId))
                    .build();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error calculating net worth", e);
            throw e;
        }
    }

    // ==================== Exception Handlers ====================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("Validation error: {}", e.getMessage());
        ErrorResponse response = ErrorResponse.of(e.getMessage(), HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception e) {
        log.error("Unexpected error: ", e);
        ErrorResponse response = ErrorResponse.of("An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR.value());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
