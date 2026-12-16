package com.rod.financialprocessor.domain.model;

import com.rod.financialprocessor.domain.exception.InvalidAmountException;
import com.rod.financialprocessor.domain.exception.InvalidTransactionStateException;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public class Transaction {

    private final String transactionId;
    private final String accountId;
    private final TransactionType type;
    private final BigDecimal amount;
    private final Currency currency;
    private volatile TransactionStatus status;

    public Transaction(String transactionId, String accountId, TransactionType type,
                       BigDecimal amount, Currency currency) {
        if (transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException("Transaction ID must not be blank");
        }
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("Account ID must not be blank");
        }
        Objects.requireNonNull(type, "Transaction type must not be null");
        Objects.requireNonNull(amount, "Amount must not be null");
        if (amount.signum() <= 0) {
            throw new InvalidAmountException("Amount must be positive");
        }

        this.transactionId = transactionId;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.currency = Objects.requireNonNull(currency, "Currency must not be null");
        this.status = TransactionStatus.PENDING;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getAccountId() {
        return accountId;
    }

    public TransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Currency getCurrency() {
        return currency;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public synchronized void transitionTo(TransactionStatus nextStatus) {
        boolean valid = switch (status) {
            case PENDING -> nextStatus == TransactionStatus.PROCESSING
                    || nextStatus == TransactionStatus.FAILED;
            case PROCESSING -> nextStatus == TransactionStatus.COMPLETED
                    || nextStatus == TransactionStatus.REJECTED
                    || nextStatus == TransactionStatus.FAILED;
            case COMPLETED, REJECTED, FAILED -> false;
        };
        if (!valid) {
            throw new InvalidTransactionStateException(
                    "Cannot transition transaction from " + status + " to " + nextStatus);
        }
        status = nextStatus;
    }
}
