package com.selvora.application.ledger;

import com.selvora.application.event.EventPublisher;
import com.selvora.domain.event.TransactionPostedEvent;
import com.selvora.domain.ledger.*;
import com.selvora.presentation.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * LedgerService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LedgerService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final EntryRepository entryRepository;
    private final EventPublisher eventPublisher;

    @Transactional
    public AccountResponse createAccount(Long userId, CreateAccountRequest request) {
        if (accountRepository.existsByOwnerIdAndAccountNumber(userId, request.getAccountNumber())) {
            throw new IllegalArgumentException("Account number already exists: " + request.getAccountNumber());
        }

        Account account = Account.builder().ownerId(userId).accountNumber(request.getAccountNumber()).name(request.getName()).type(Account.AccountType.valueOf(request.getType())).subType(Account.AccountSubType.valueOf(request.getSubType())).status(Account.AccountStatus.ACTIVE).description(request.getDescription()).build();

        Account saved = accountRepository.save(account);
        log.info("Account created: {} for user: {}", saved.getAccountNumber(), userId);

        return AccountResponse.from(saved, BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccounts(Long userId) {
        return accountRepository.findByOwnerId(userId).stream().map(account -> AccountResponse.from(account, calculateAccountBalance(account.getId()))).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long userId, Long accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found: " + accountId));

        if (!account.getOwnerId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized access to account");
        }

        BigDecimal balance = calculateAccountBalance(accountId);
        return AccountResponse.from(account, balance);
    }


    @Transactional
    public TransactionResponse createTransaction(Long userId, CreateTransactionRequest request) {
        // Validate all accounts belong to user
        for (EntryRequest entryRequest : request.getEntries()) {
            Account account = accountRepository.findById(entryRequest.getAccountId()).orElseThrow(() -> new IllegalArgumentException("Account not found"));
            if (!account.getOwnerId().equals(userId)) {
                throw new IllegalArgumentException("Unauthorized access to account");
            }
        }

        Transaction transaction = Transaction.builder().ownerId(userId).description(request.getDescription()).transactionDate(request.getTransactionDate()).status(Transaction.TransactionStatus.DRAFT).build();

        // Create entries
        for (EntryRequest entryRequest : request.getEntries()) {
            Account account = accountRepository.findById(entryRequest.getAccountId()).orElseThrow();

            Entry entry = Entry.builder().transactionId(transaction.getId()).account(account).type(Entry.EntryType.valueOf(entryRequest.getType())).amount(entryRequest.getAmount()).description(entryRequest.getDescription()).referenceType(entryRequest.getReferenceType()).referenceId(entryRequest.getReferenceId()).unitPrice(entryRequest.getUnitPrice()).quantity(entryRequest.getQuantity()).build();

            transaction.getEntries().add(entry);
        }

        if (!transaction.isBalanced()) {
            throw new IllegalArgumentException("Transaction is not balanced. Debits must equal credits.");
        }

        Transaction saved = transactionRepository.save(transaction);
        log.info("Transaction created (DRAFT): {} for user: {}", saved.getId(), userId);

        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse postTransaction(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findByIdAndOwnerId(transactionId, userId).orElseThrow(() -> new IllegalArgumentException("Transaction not found"));

        if (!transaction.isBalanced()) {
            throw new IllegalArgumentException("Cannot post unbalanced transaction");
        }

        transaction.setStatus(Transaction.TransactionStatus.POSTED);
        Transaction saved = transactionRepository.save(transaction);

        // ✨ NEW: Publish event so other systems know about this transaction
        TransactionPostedEvent event = new TransactionPostedEvent(saved.getId(), userId, saved.getDescription(), saved.getAmount(), saved.getEntries().size());
        eventPublisher.publish(event);

        log.info("Transaction posted: {} for user: {}", saved.getId(), userId);

        return TransactionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findByIdAndOwnerId(transactionId, userId).orElseThrow(() -> new IllegalArgumentException("Transaction not found"));

        return TransactionResponse.from(transaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(Long userId, LocalDate startDate, LocalDate endDate) {
        return transactionRepository.findByOwnerIdAndTransactionDateBetween(userId, startDate, endDate).stream().map(TransactionResponse::from).collect(Collectors.toList());
    }

    // ==================== Helper Methods ====================

    private BigDecimal calculateAccountBalance(Long accountId) {
        List<Entry> entries = entryRepository.findByAccountId(accountId);

        BigDecimal debitSum = entries.stream().filter(e -> e.getType() == Entry.EntryType.DEBIT).map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal creditSum = entries.stream().filter(e -> e.getType() == Entry.EntryType.CREDIT).map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return debitSum.subtract(creditSum);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateNetWorth(Long userId) {
        List<Account> accounts = accountRepository.findByOwnerId(userId);

        return accounts.stream().map(account -> {
            BigDecimal balance = calculateAccountBalance(account.getId());

            // Assets and expenses are positive, others are subtracted
            if (account.getType() == Account.AccountType.ASSET || account.getType() == Account.AccountType.EXPENSE) {
                return balance;
            } else {
                return balance.negate();
            }
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
