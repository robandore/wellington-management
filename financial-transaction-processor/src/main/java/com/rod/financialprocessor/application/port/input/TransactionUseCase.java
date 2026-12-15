package com.rod.financialprocessor.application.port.input;

import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionType;

import java.math.BigDecimal;
import java.util.Currency;

public interface TransactionUseCase {

    Transaction submitTransaction(String transactionId, String accountId, TransactionType type,
                                  BigDecimal amount, Currency currency);

    Transaction getTransaction(String transactionId);
}
