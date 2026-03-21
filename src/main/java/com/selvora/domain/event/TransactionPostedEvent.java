package com.selvora.domain.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class TransactionPostedEvent extends LedgerEvent {

    private Long transactionId;
    private Long userId;
    private String description;
    private BigDecimal amount;
    private int entryCount;
    private LocalDateTime transactionDate;


    public TransactionPostedEvent(Long transactionId, Long userId, String description, BigDecimal amount, int entryCount) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.description = description;
        this.amount = amount;
        this.entryCount = entryCount;
        this.setEventId(generateEventId());
        this.setAggregateId(transactionId);
        this.setAggregateType("TRANSACTION");
        this.setTimestamp(LocalDateTime.now());
    }

    @Override
    public String getEventType() {
        return "TRANSACTION_POSTED";
    }
}