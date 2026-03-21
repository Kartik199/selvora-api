package com.selvora.presentation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * CreateTransactionRequest DTO
 * Request to create a new transaction with entries
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTransactionRequest {
    
    private String description;
    private LocalDate transactionDate;
    private List<EntryRequest> entries;
}
