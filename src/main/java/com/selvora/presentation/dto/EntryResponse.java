package com.selvora.presentation.dto;

import com.selvora.domain.ledger.Entry;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * EntryResponse DTO
 * Response with entry information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EntryResponse {

    private Long id;
    private Long accountId;
    private String accountName;
    @Schema(allowableValues = {"DEBIT", "CREDIT"})
    private String type;
    private BigDecimal amount;
    private String description;
    
    public static EntryResponse from(Entry entry) {
        return EntryResponse.builder()
                .id(entry.getId())
                .accountId(entry.getAccount().getId())
                .accountName(entry.getAccount().getName())
                .type(entry.getType().toString())
                .amount(entry.getAmount())
                .description(entry.getDescription())
                .build();
    }
}
