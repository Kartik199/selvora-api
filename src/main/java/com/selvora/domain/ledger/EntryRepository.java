package com.selvora.domain.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EntryRepository extends JpaRepository<Entry, Long> {
    
    List<Entry> findByTransactionId(Long transactionId);
    
    List<Entry> findByAccountId(Long accountId);
    
    List<Entry> findByAccountIdAndType(Long accountId, Entry.EntryType type);
}
