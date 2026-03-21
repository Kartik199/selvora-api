package com.selvora.presentation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * EntryRequest DTO
 * Represents a single entry request for creating transactions
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EntryRequest {
    
    private Long accountId;
    private String type;  // DEBIT or CREDIT
    private BigDecimal amount;
    private String description;
    private String referenceType;
    private Long referenceId;
    private BigDecimal unitPrice;
    private BigDecimal quantity;
}
