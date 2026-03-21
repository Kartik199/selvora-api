package com.selvora.domain.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    
    List<Account> findByOwnerId(Long ownerId);
    
    List<Account> findByOwnerIdAndType(Long ownerId, Account.AccountType type);
    
    Optional<Account> findByOwnerIdAndAccountNumber(Long ownerId, String accountNumber);
    
    boolean existsByOwnerIdAndAccountNumber(Long ownerId, String accountNumber);
}
