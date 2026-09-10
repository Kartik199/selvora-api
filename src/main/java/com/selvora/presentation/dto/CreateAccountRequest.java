package com.selvora.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAccountRequest {

    @NotBlank(message = "Account name is required")
    private String name;

    @NotBlank(message = "Account number is required")
    private String accountNumber;

    @NotBlank(message = "Account type is required")
    @Schema(allowableValues = {"ASSET", "LIABILITY", "EQUITY", "INCOME", "EXPENSE"})
    private String type;

    @NotBlank(message = "Account sub-type is required")
    @Schema(allowableValues = {
            "BANK_ACCOUNT", "CASH", "MUTUAL_FUND", "EQUITY_STOCK", "ETF", "GOLD",
            "FIXED_DEPOSIT", "RECURRING_DEPOSIT", "GOVERNMENT_SCHEME", "RETIREMENT_ACCOUNT",
            "HOME_LOAN", "CAR_LOAN", "BIKE_LOAN", "PERSONAL_LOAN", "CREDIT_CARD",
            "SALARY_INCOME", "BONUS_INCOME", "DIVIDEND_INCOME", "INTEREST_INCOME", "GIFT_INCOME", "OTHER_INCOME",
            "INSURANCE_PREMIUM", "LOAN_INTEREST", "MISC_EXPENSE", "UTILITIES", "GROCERIES", "TRANSPORTATION",
            "OPENING_BALANCE", "RETAINED_EARNINGS"
    })
    private String subType;

    private String description;
}
