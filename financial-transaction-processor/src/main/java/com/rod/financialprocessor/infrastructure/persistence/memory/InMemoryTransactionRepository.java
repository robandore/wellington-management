package com.rod.financialprocessor.infrastructure.persistence.memory;

import com.rod.financialprocessor.application.port.output.TransactionRepository;
import com.rod.financialprocessor.domain.model.Transaction;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTransactionRepository implements TransactionRepository {

    private final ConcurrentHashMap<String, Transaction> transactions = new ConcurrentHashMap<>();

    @Override
    public Optional<Transaction> saveIfAbsent(Transaction transaction) {
        Transaction existing = transactions.putIfAbsent(transaction.getTransactionId(), transaction);
        return Optional.ofNullable(existing);
    }

    @Override
    public Optional<Transaction> findById(String transactionId) {
        return Optional.ofNullable(transactions.get(transactionId));
    }
}
