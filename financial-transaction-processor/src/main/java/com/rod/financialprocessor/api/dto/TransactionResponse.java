package com.rod.financialprocessor.api.dto;

import com.rod.financialprocessor.domain.model.TransactionStatus;
import com.rod.financialprocessor.domain.model.TransactionType;

import java.math.BigDecimal;

public record TransactionResponse(String transactionId, String accountId, TransactionType type,
                                  BigDecimal amount, String currency, TransactionStatus status) {
}
