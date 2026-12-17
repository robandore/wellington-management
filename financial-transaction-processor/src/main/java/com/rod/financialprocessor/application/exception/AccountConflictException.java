package com.rod.financialprocessor.application.exception;

public class AccountConflictException extends RuntimeException {

    public AccountConflictException(String accountId) {
        super("Account ID already exists: " + accountId);
    }
}
