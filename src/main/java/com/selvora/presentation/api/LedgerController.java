package com.selvora.presentation.api;

import com.selvora.application.ledger.LedgerService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.*;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<AccountResponse>> getAccounts() {
        Long userId = extractUserId();
        List<AccountResponse> accounts = ledgerService.getAccounts(userId);
        log.debug("Retrieved {} accounts for user {}", accounts.size(), userId);
        return ResponseEntity.ok(accounts);
    }

    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest createAccountRequest) {
        Long userId = extractUserId();
        AccountResponse account = ledgerService.createAccount(userId, createAccountRequest);
        log.info("Created account {} for user {}", account.getAccountNumber(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(account);
    }

    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable Long accountId) {
        Long userId = extractUserId();
        AccountResponse account = ledgerService.getAccount(userId, accountId);
        log.debug("Retrieved account {} for user {}", accountId, userId);
        return ResponseEntity.ok(account);
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(@Valid @RequestBody CreateTransactionRequest createTransactionRequest) {
        Long userId = extractUserId();
        TransactionResponse transaction = ledgerService.createTransaction(userId, createTransactionRequest);
        log.info("Created transaction {} (DRAFT) for user {}", transaction.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
    }

    @PostMapping("/transactions/{transactionId}/post")
    public ResponseEntity<TransactionResponse> postTransaction(@PathVariable Long transactionId) {
        Long userId = extractUserId();
        TransactionResponse transaction = ledgerService.postTransaction(userId, transactionId);
        log.info("Posted transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        Long userId = extractUserId();
        LocalDate actualStartDate = startDate != null ? startDate : LocalDate.now().minusDays(90);
        LocalDate actualEndDate = endDate != null ? endDate : LocalDate.now();
        List<TransactionResponse> transactions = ledgerService.getTransactions(userId, actualStartDate, actualEndDate);
        log.debug("Retrieved {} transactions for user {} between {} and {}",
                transactions.size(), userId, actualStartDate, actualEndDate);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/transactions/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable Long transactionId) {
        Long userId = extractUserId();
        TransactionResponse transaction = ledgerService.getTransaction(userId, transactionId);
        log.debug("Retrieved transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/net-worth")
    public ResponseEntity<Map<String, Object>> getNetWorth() {
        Long userId = extractUserId();
        BigDecimal netWorth = ledgerService.calculateNetWorth(userId);
        log.debug("Net worth for user {}: {}", userId, netWorth);
        return ResponseEntity.ok(Map.of("userId", userId, "netWorth", netWorth));
    }
}
