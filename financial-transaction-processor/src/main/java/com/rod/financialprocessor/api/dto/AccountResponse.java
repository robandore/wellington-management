package com.rod.financialprocessor.api.dto;

import java.math.BigDecimal;

public record AccountResponse(String accountId, BigDecimal balance, String currency) {
}
