package com.selvora.domain.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EntryRepository extends JpaRepository<Entry, Long> {

    List<Entry> findByTransactionId(Long transactionId);

    List<Entry> findByAccountId(Long accountId);

    List<Entry> findByAccountIdAndType(Long accountId, Entry.EntryType type);

    // Only entries from POSTED transactions count toward balances
    @Query("SELECT e FROM Entry e WHERE e.account.id = :accountId AND e.transaction.status = 'POSTED'")
    List<Entry> findPostedByAccountId(@Param("accountId") Long accountId);
}
