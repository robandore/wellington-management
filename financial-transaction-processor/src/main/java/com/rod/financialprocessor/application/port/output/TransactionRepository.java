package com.rod.financialprocessor.application.port.output;

import com.rod.financialprocessor.domain.model.Transaction;

import java.util.Optional;

public interface TransactionRepository {

    Optional<Transaction> saveIfAbsent(Transaction transaction);

    Optional<Transaction> findById(String transactionId);
}
