package com.selvora.domain.ledger;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entry Entity
 * <p>
 * Represents a single entry (debit or credit) in a transaction.
 * Part of double-entry bookkeeping system.
 */
@Entity
@Table(name = "entries", indexes = {
        @Index(name = "idx_transaction_id", columnList = "transaction_id"),
        @Index(name = "idx_account_id", columnList = "account_id"),
        @Index(name = "idx_entry_type", columnList = "type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Entry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntryType type;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(length = 500)
    private String description;

    @Column(length = 100)
    private String referenceType;

    @Column()
    private Long referenceId;

    @Column()
    private BigDecimal unitPrice;

    @Column()
    private BigDecimal quantity;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // ==================== Enums ====================

    /**
     * EntryType Enum
     * Represents whether entry is a debit or credit
     */
    public enum EntryType {
        DEBIT("Debit"),
        CREDIT("Credit");

        private final String displayName;

        EntryType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
