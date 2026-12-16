package com.rod.financialprocessor.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotBlank String accountId,
        @NotNull @DecimalMin("0.0") BigDecimal initialBalance,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
}
