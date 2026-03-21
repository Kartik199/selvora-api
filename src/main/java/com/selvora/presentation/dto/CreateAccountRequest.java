package com.selvora.presentation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * CreateAccountRequest DTO
 * Request to create a new account
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAccountRequest {
    
    private String accountNumber;
    private String name;
    private String type;          // ASSET, LIABILITY, EQUITY, INCOME, EXPENSE
    private String subType;       // BANK_ACCOUNT, HOME_LOAN, etc.
    private String description;
}
