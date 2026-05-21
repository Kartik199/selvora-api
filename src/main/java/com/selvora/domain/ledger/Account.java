package com.selvora.domain.ledger;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Account Entity
 * 
 * Represents a ledger account in the double-entry bookkeeping system.
 * Account balance is NEVER edited directly - it is calculated from entries.
 */
@Entity
@Table(name = "accounts", indexes = {
        @Index(name = "idx_owner_id", columnList = "owner_id"),
        @Index(name = "idx_account_type", columnList = "type"),
        @Index(name = "idx_account_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String accountNumber;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountSubType subType;

    @Column(nullable = false)
    private Long ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status;

    @Column(length = 500)
    private String description;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // ==================== Enums ====================

    /**
     * AccountType Enum
     * Represents the five fundamental account types in double-entry bookkeeping
     */
    public enum AccountType {
        ASSET("Asset"),
        LIABILITY("Liability"),
        EQUITY("Equity"),
        INCOME("Income"),
        EXPENSE("Expense");

        private final String displayName;

        AccountType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * AccountSubType Enum
     * Detailed account subtypes for better organization
     */
    public enum AccountSubType {
        // ASSET subtypes
        BANK_ACCOUNT("Bank Account"),
        CASH("Cash"),
        MUTUAL_FUND("Mutual Fund"),
        EQUITY_STOCK("Equity Stock"),
        ETF("ETF"),
        GOLD("Gold"),
        FIXED_DEPOSIT("Fixed Deposit"),
        RECURRING_DEPOSIT("Recurring Deposit"),
        GOVERNMENT_SCHEME("Government Scheme"),
        RETIREMENT_ACCOUNT("Retirement Account"),

        // LIABILITY subtypes
        HOME_LOAN("Home Loan"),
        CAR_LOAN("Car Loan"),
        BIKE_LOAN("Bike Loan"),
        PERSONAL_LOAN("Personal Loan"),
        CREDIT_CARD("Credit Card"),

        // INCOME subtypes
        SALARY_INCOME("Salary Income"),
        BONUS_INCOME("Bonus Income"),
        DIVIDEND_INCOME("Dividend Income"),
        INTEREST_INCOME("Interest Income"),
        GIFT_INCOME("Gift Income"),
        OTHER_INCOME("Other Income"),

        // EXPENSE subtypes
        INSURANCE_PREMIUM("Insurance Premium"),
        LOAN_INTEREST("Loan Interest"),
        MISC_EXPENSE("Miscellaneous Expense"),
        UTILITIES("Utilities"),
        GROCERIES("Groceries"),
        TRANSPORTATION("Transportation"),

        // EQUITY subtypes
        OPENING_BALANCE("Opening Balance"),
        RETAINED_EARNINGS("Retained Earnings");

        private final String displayName;

        AccountSubType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * AccountStatus Enum
     * Represents the status of an account
     */
    public enum AccountStatus {
        ACTIVE("Active"),
        INACTIVE("Inactive"),
        ARCHIVED("Archived");

        private final String displayName;

        AccountStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
