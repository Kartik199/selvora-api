package com.selvora.presentation.dto.goal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LinkAssetRequest {

    @NotBlank
    private String linkedType;

    @NotNull
    private Long linkedId;

    private String notes;
}
