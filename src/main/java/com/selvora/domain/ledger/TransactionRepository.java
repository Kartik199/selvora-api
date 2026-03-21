package com.selvora.domain.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    
    List<Transaction> findByOwnerId(Long ownerId);
    
    List<Transaction> findByOwnerIdAndTransactionDateBetween(Long ownerId, LocalDate startDate, LocalDate endDate);
    
    List<Transaction> findByOwnerIdAndStatus(Long ownerId, Transaction.TransactionStatus status);
    
    Optional<Transaction> findByIdAndOwnerId(Long id, Long ownerId);
}
