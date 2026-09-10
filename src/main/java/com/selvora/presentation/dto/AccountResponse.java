package com.selvora.presentation.dto;

import com.selvora.domain.ledger.Account;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @Schema(allowableValues = {"ASSET", "LIABILITY", "EQUITY", "INCOME", "EXPENSE"})
    private String type;
    @Schema(allowableValues = {
            "BANK_ACCOUNT", "CASH", "MUTUAL_FUND", "EQUITY_STOCK", "ETF", "GOLD",
            "FIXED_DEPOSIT", "RECURRING_DEPOSIT", "GOVERNMENT_SCHEME", "RETIREMENT_ACCOUNT",
            "HOME_LOAN", "CAR_LOAN", "BIKE_LOAN", "PERSONAL_LOAN", "CREDIT_CARD",
            "SALARY_INCOME", "BONUS_INCOME", "DIVIDEND_INCOME", "INTEREST_INCOME", "GIFT_INCOME", "OTHER_INCOME",
            "INSURANCE_PREMIUM", "LOAN_INTEREST", "MISC_EXPENSE", "UTILITIES", "GROCERIES", "TRANSPORTATION",
            "OPENING_BALANCE", "RETAINED_EARNINGS"
    })
    private String subType;
    private BigDecimal balance;
    @Schema(allowableValues = {"ACTIVE", "INACTIVE", "ARCHIVED"})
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
