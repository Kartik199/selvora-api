package com.selvora.presentation.dto;

import com.selvora.domain.ledger.Account;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * AccountResponse DTO
 * Response with account information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountResponse {
    
    private Long id;
    private String accountNumber;
    private String name;
    private String type;
    private String subType;
    private BigDecimal balance;
    private String status;
    private String description;
    
    public static AccountResponse from(Account account, BigDecimal balance) {
        return AccountResponse.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .name(account.getName())
                .type(account.getType().toString())
                .subType(account.getSubType().toString())
                .balance(balance)
                .status(account.getStatus().toString())
                .description(account.getDescription())
                .build();
    }
}
