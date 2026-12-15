package com.rod.financialprocessor.domain.exception;

public class InvalidTransactionStateException extends IllegalStateException {

    public InvalidTransactionStateException(String message) {
        super(message);
    }
}
