package com.selvora.domain.ledger;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Transaction Entity
 * 
 * Represents a financial transaction with one or more entries.
 * Core rule: Sum of debits MUST equal sum of credits
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_owner_id", columnList = "owner_id"),
        @Index(name = "idx_transaction_date", columnList = "transaction_date"),
        @Index(name = "idx_transaction_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false)
    private LocalDate transactionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "transaction_id")
    @Builder.Default
    private List<Entry> entries = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // ==================== Helper Methods ====================

    /**
     * Check if transaction is balanced (debits == credits)
     */
    public boolean isBalanced() {
        BigDecimal totalDebits = getTotalDebits();
        BigDecimal totalCredits = getTotalCredits();
        return totalDebits.compareTo(totalCredits) == 0;
    }

    /**
     * Get total amount of debit entries
     */
    public BigDecimal getTotalDebits() {
        return entries.stream()
                .filter(e -> e.getType() == Entry.EntryType.DEBIT)
                .map(Entry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Get total amount of credit entries
     */
    public BigDecimal getTotalCredits() {
        return entries.stream()
                .filter(e -> e.getType() == Entry.EntryType.CREDIT)
                .map(Entry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Get total amount (either debits or credits, they should be equal)
     */
    public BigDecimal getAmount() {
        return getTotalDebits();
    }

    // ==================== Enums ====================

    /**
     * TransactionStatus Enum
     * Represents the status of a transaction
     */
    public enum TransactionStatus {
        DRAFT("Draft"),
        POSTED("Posted"),
        CANCELLED("Cancelled");

        private final String displayName;

        TransactionStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
