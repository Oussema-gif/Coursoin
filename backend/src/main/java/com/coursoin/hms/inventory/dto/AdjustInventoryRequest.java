package com.coursoin.hms.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AdjustInventoryRequest(
        @NotNull
        @jakarta.validation.constraints.Digits(integer = 15, fraction = 4)
        BigDecimal quantityDelta,

        @NotBlank
        @Size(max = 512)
        String reason
) {
}
