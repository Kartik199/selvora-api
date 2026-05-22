package com.selvora.domain.recurring;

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
@Table(name = "recurring_events", indexes = {
        @Index(name = "idx_recurring_owner_id", columnList = "owner_id"),
        @Index(name = "idx_recurring_status", columnList = "status"),
        @Index(name = "idx_recurring_next_due", columnList = "next_due_date")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecurringEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType eventType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Frequency frequency;

    @Column(nullable = false)
    private LocalDate nextDueDate;

    private LocalDate endDate;

    private Long accountId;
    private Long loanId;
    private Long assetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventStatus status;

    @Column(length = 500)
    private String notes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public enum EventType {
        SIP, EMI, INSURANCE_PREMIUM, RECURRING_DEPOSIT, SUBSCRIPTION, OTHER
    }

    public enum Frequency {
        DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY
    }

    public enum EventStatus {
        ACTIVE, PAUSED, COMPLETED
    }

    public LocalDate nextDueDateAfter(LocalDate from) {
        LocalDate next = nextDueDate;
        while (!next.isAfter(from)) {
            next = advance(next);
        }
        return next;
    }

    private LocalDate advance(LocalDate date) {
        return switch (frequency) {
            case DAILY -> date.plusDays(1);
            case WEEKLY -> date.plusWeeks(1);
            case MONTHLY -> date.plusMonths(1);
            case QUARTERLY -> date.plusMonths(3);
            case YEARLY -> date.plusYears(1);
        };
    }
}
