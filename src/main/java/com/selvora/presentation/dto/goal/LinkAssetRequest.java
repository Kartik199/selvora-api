package com.selvora.presentation.dto.goal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LinkAssetRequest {

    @NotBlank
    @Schema(allowableValues = {"ASSET", "ACCOUNT"})
    private String linkedType;

    @NotNull
    private Long linkedId;

    private String notes;
}
