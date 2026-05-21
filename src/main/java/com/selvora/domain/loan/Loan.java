package com.selvora.domain.loan;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "loans", indexes = {
        @Index(name = "idx_loan_owner_id", columnList = "owner_id"),
        @Index(name = "idx_loan_status", columnList = "status"),
        @Index(name = "idx_loan_type", columnList = "loan_type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "loan_type")
    private LoanType loanType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal principal;

    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal interestRate;

    @Column(nullable = false)
    private Integer tenureMonths;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal emiAmount;

    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    @Column(length = 255)
    private String lender;

    @Column(length = 500)
    private String notes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public enum LoanType {
        HOME_LOAN("Home Loan"),
        CAR_LOAN("Car Loan"),
        BIKE_LOAN("Bike Loan"),
        PERSONAL_LOAN("Personal Loan"),
        EDUCATION_LOAN("Education Loan"),
        GOLD_LOAN("Gold Loan"),
        OTHER("Other");

        private final String displayName;

        LoanType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum LoanStatus {
        ACTIVE, CLOSED, PREPAID
    }
}
