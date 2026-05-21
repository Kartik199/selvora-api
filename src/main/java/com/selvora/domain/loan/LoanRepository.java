package com.selvora.domain.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    Optional<Loan> findByIdAndOwnerId(Long id, Long ownerId);
    List<Loan> findByOwnerIdAndStatus(Long ownerId, Loan.LoanStatus status);
}
