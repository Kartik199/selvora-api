package com.selvora.presentation.dto.investment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CreateAssetRequest {

    @NotBlank
    private String name;

    private String symbol;

    private String isin;

    @NotNull
    @Pattern(regexp = "MUTUAL_FUND|EQUITY|ETF|GOLD|FIXED_DEPOSIT|RECURRING_DEPOSIT|NPS|GOVERNMENT_SCHEME",
             message = "type must be a valid AssetType")
    private String type;

    private String mfSchemeCode;

    private String description;
}
