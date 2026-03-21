package com.selvora.presentation.dto;

import com.selvora.domain.ledger.Account;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * CreateAccountRequest DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAccountRequest {
    private String name;
    private String accountNumber;
    private String type;
    private String subType;
    private String description;
}
