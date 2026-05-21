package com.selvora.presentation.api;

import com.selvora.application.ledger.LedgerService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ledger")
@Slf4j
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    private Long extractUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return userId;
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<AccountResponse>> getAccounts(HttpServletRequest request) {
        Long userId = extractUserId(request);
        List<AccountResponse> accounts = ledgerService.getAccounts(userId);
        log.debug("Retrieved {} accounts for user {}", accounts.size(), userId);
        return ResponseEntity.ok(accounts);
    }

    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> createAccount(
            HttpServletRequest request,
            @Valid @RequestBody CreateAccountRequest createAccountRequest) {
        Long userId = extractUserId(request);
        AccountResponse account = ledgerService.createAccount(userId, createAccountRequest);
        log.info("Created account {} for user {}", account.getAccountNumber(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(account);
    }

    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<AccountResponse> getAccount(
            HttpServletRequest request,
            @PathVariable Long accountId) {
        Long userId = extractUserId(request);
        AccountResponse account = ledgerService.getAccount(userId, accountId);
        log.debug("Retrieved account {} for user {}", accountId, userId);
        return ResponseEntity.ok(account);
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(
            HttpServletRequest request,
            @Valid @RequestBody CreateTransactionRequest createTransactionRequest) {
        Long userId = extractUserId(request);
        TransactionResponse transaction = ledgerService.createTransaction(userId, createTransactionRequest);
        log.info("Created transaction {} (DRAFT) for user {}", transaction.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
    }

    @PostMapping("/transactions/{transactionId}/post")
    public ResponseEntity<TransactionResponse> postTransaction(
            HttpServletRequest request,
            @PathVariable Long transactionId) {
        Long userId = extractUserId(request);
        TransactionResponse transaction = ledgerService.postTransaction(userId, transactionId);
        log.info("Posted transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            HttpServletRequest request,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        Long userId = extractUserId(request);
        LocalDate actualStartDate = startDate != null ? startDate : LocalDate.now().minusDays(90);
        LocalDate actualEndDate = endDate != null ? endDate : LocalDate.now();
        List<TransactionResponse> transactions = ledgerService.getTransactions(userId, actualStartDate, actualEndDate);
        log.debug("Retrieved {} transactions for user {} between {} and {}",
                transactions.size(), userId, actualStartDate, actualEndDate);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/transactions/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(
            HttpServletRequest request,
            @PathVariable Long transactionId) {
        Long userId = extractUserId(request);
        TransactionResponse transaction = ledgerService.getTransaction(userId, transactionId);
        log.debug("Retrieved transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/net-worth")
    public ResponseEntity<Map<String, Object>> getNetWorth(HttpServletRequest request) {
        Long userId = extractUserId(request);
        BigDecimal netWorth = ledgerService.calculateNetWorth(userId);
        log.debug("Net worth for user {}: {}", userId, netWorth);
        return ResponseEntity.ok(Map.of("userId", userId, "netWorth", netWorth));
    }
}
