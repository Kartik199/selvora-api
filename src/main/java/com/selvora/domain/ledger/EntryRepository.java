package com.selvora.domain.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface EntryRepository extends JpaRepository<Entry, Long> {

    List<Entry> findByTransactionId(Long transactionId);

    List<Entry> findByAccountId(Long accountId);

    List<Entry> findByAccountIdAndType(Long accountId, Entry.EntryType type);

    // Only entries from POSTED transactions count toward balances.
    // Aggregated in SQL (SUM per account/type) instead of loading every entry row,
    // and batched across accountIds to avoid one query per account.
    @Query("SELECT e.account.id AS accountId, e.type AS type, SUM(e.amount) AS total " +
            "FROM Entry e WHERE e.transaction.status = 'POSTED' AND e.account.id IN :accountIds " +
            "GROUP BY e.account.id, e.type")
    List<AccountBalanceRow> sumPostedAmountsByAccountIds(@Param("accountIds") List<Long> accountIds);

    interface AccountBalanceRow {
        Long getAccountId();
        Entry.EntryType getType();
        BigDecimal getTotal();
    }

    // Cash flow for a date range, aggregated in SQL instead of loading every entry for
    // every income/expense account and filtering by transaction membership in Java.
    @Query("SELECT a.type AS accountType, a.subType AS subType, e.type AS entryType, SUM(e.amount) AS total " +
            "FROM Entry e JOIN e.transaction t JOIN e.account a " +
            "WHERE t.ownerId = :userId AND t.status = 'POSTED' " +
            "AND t.transactionDate BETWEEN :from AND :to AND a.type IN :accountTypes " +
            "GROUP BY a.type, a.subType, e.type")
    List<CashFlowRow> aggregateCashFlow(@Param("userId") Long userId,
                                         @Param("from") java.time.LocalDate from,
                                         @Param("to") java.time.LocalDate to,
                                         @Param("accountTypes") List<Account.AccountType> accountTypes);

    interface CashFlowRow {
        Account.AccountType getAccountType();
        Account.AccountSubType getSubType();
        Entry.EntryType getEntryType();
        BigDecimal getTotal();
    }
}
