package com.rod.financialprocessor.application.exception;

public class TransactionConflictException extends RuntimeException {

    public TransactionConflictException(String transactionId) {
        super("Transaction ID already exists with different data: " + transactionId);
    }
}
