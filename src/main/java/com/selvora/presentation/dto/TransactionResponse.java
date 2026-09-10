package com.selvora.presentation.dto;

import com.selvora.domain.ledger.Transaction;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * TransactionResponse DTO
 * Response with transaction information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {

    private Long id;
    private String description;
    private LocalDate transactionDate;
    @Schema(allowableValues = {"DRAFT", "POSTED", "CANCELLED"})
    private String status;
    private BigDecimal amount;
    private List<EntryResponse> entries;
    
    public static TransactionResponse from(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .status(transaction.getStatus().toString())
                .amount(transaction.getAmount())
                .entries(transaction.getEntries().stream()
                        .map(EntryResponse::from)
                        .collect(Collectors.toList()))
                .build();
    }
}
