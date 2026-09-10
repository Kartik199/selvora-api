package com.selvora.presentation.api;

import com.selvora.application.ledger.LedgerService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Ledger", description = "Double-entry accounts, transactions, and net worth")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @Operation(summary = "List accounts", description = "Returns all accounts owned by the authenticated user, each with its live derived balance.")
    @GetMapping("/accounts")
    public ResponseEntity<List<AccountResponse>> getAccounts(@CurrentUserId Long userId) {
        List<AccountResponse> accounts = ledgerService.getAccounts(userId);
        log.debug("Retrieved {} accounts for user {}", accounts.size(), userId);
        return ResponseEntity.ok(accounts);
    }

    @Operation(summary = "Create account", description = "Creates a new ledger account (e.g. bank account, credit card, income source).")
    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> createAccount(@CurrentUserId Long userId, @Valid @RequestBody CreateAccountRequest createAccountRequest) {
        AccountResponse account = ledgerService.createAccount(userId, createAccountRequest);
        log.info("Created account {} for user {}", account.getAccountNumber(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(account);
    }

    @Operation(summary = "Get account", description = "Returns a single account with its live derived balance.")
    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<AccountResponse> getAccount(@CurrentUserId Long userId, @PathVariable Long accountId) {
        AccountResponse account = ledgerService.getAccount(userId, accountId);
        log.debug("Retrieved account {} for user {}", accountId, userId);
        return ResponseEntity.ok(account);
    }

    @Operation(summary = "Create transaction", description = "Creates a transaction in DRAFT status. Debit and credit entries must balance; the transaction has no effect on balances until posted.")
    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(@CurrentUserId Long userId, @Valid @RequestBody CreateTransactionRequest createTransactionRequest) {
        TransactionResponse transaction = ledgerService.createTransaction(userId, createTransactionRequest);
        log.info("Created transaction {} (DRAFT) for user {}", transaction.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
    }

    @Operation(summary = "Post transaction", description = "Finalizes a DRAFT transaction, making its entries count toward account balances and net worth.")
    @PostMapping("/transactions/{transactionId}/post")
    public ResponseEntity<TransactionResponse> postTransaction(@CurrentUserId Long userId, @PathVariable Long transactionId) {
        TransactionResponse transaction = ledgerService.postTransaction(userId, transactionId);
        log.info("Posted transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @Operation(summary = "List transactions", description = "Returns transactions in a date range (defaults to the last 90 days if unspecified).")
    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @CurrentUserId Long userId,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        LocalDate actualStartDate = startDate != null ? startDate : LocalDate.now().minusDays(90);
        LocalDate actualEndDate = endDate != null ? endDate : LocalDate.now();
        List<TransactionResponse> transactions = ledgerService.getTransactions(userId, actualStartDate, actualEndDate);
        log.debug("Retrieved {} transactions for user {} between {} and {}",
                transactions.size(), userId, actualStartDate, actualEndDate);
        return ResponseEntity.ok(transactions);
    }

    @Operation(summary = "Get transaction", description = "Returns a single transaction with its entries.")
    @GetMapping("/transactions/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(@CurrentUserId Long userId, @PathVariable Long transactionId) {
        TransactionResponse transaction = ledgerService.getTransaction(userId, transactionId);
        log.debug("Retrieved transaction {} for user {}", transactionId, userId);
        return ResponseEntity.ok(transaction);
    }

    @Operation(summary = "Get net worth", description = "Returns net worth derived purely from ledger ASSET and LIABILITY account balances (see /api/v1/analytics/net-worth for the enhanced version including investments).")
    @GetMapping("/net-worth")
    public ResponseEntity<Map<String, Object>> getNetWorth(@CurrentUserId Long userId) {
        BigDecimal netWorth = ledgerService.calculateNetWorth(userId);
        log.debug("Net worth for user {}: {}", userId, netWorth);
        return ResponseEntity.ok(Map.of("userId", userId, "netWorth", netWorth));
    }
}
