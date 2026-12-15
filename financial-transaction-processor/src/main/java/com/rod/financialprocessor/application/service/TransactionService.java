package com.rod.financialprocessor.application.service;

import com.rod.financialprocessor.application.exception.TransactionNotFoundException;
import com.rod.financialprocessor.application.exception.TransactionConflictException;
import com.rod.financialprocessor.application.port.input.TransactionUseCase;
import com.rod.financialprocessor.application.port.output.TransactionProcessor;
import com.rod.financialprocessor.application.port.output.TransactionRepository;
import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionType;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;
import java.util.Optional;

public class TransactionService implements TransactionUseCase {

    private final TransactionRepository transactionRepository;
    private final TransactionProcessor transactionProcessor;

    public TransactionService(TransactionRepository transactionRepository, TransactionProcessor transactionProcessor) {
        this.transactionRepository = Objects.requireNonNull(transactionRepository,
                "Transaction repository must not be null");
        this.transactionProcessor = Objects.requireNonNull(transactionProcessor,
                "Transaction processor must not be null");
    }

    @Override
    public Transaction submitTransaction(String transactionId, String accountId, TransactionType type,
                                         BigDecimal amount, Currency currency) {
        Transaction transaction = new Transaction(transactionId, accountId, type, amount, currency);
        Optional<Transaction> existing = transactionRepository.saveIfAbsent(transaction);
        if (existing.isPresent()) {
            if (!hasSameRequestData(existing.get(), transaction)) {
                throw new TransactionConflictException(transactionId);
            }
            return existing.get();
        }

        transactionProcessor.submit(transaction);
        return transaction;
    }

    private boolean hasSameRequestData(Transaction existing, Transaction requested) {
        return existing.getAccountId().equals(requested.getAccountId())
                && existing.getType() == requested.getType()
                && existing.getAmount().compareTo(requested.getAmount()) == 0
                && existing.getCurrency().equals(requested.getCurrency());
    }

    @Override
    public Transaction getTransaction(String transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
    }
}
