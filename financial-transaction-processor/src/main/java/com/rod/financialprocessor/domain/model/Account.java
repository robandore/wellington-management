package com.rod.financialprocessor.domain.model;

import com.rod.financialprocessor.domain.exception.CurrencyMismatchException;
import com.rod.financialprocessor.domain.exception.InsufficientFundsException;
import com.rod.financialprocessor.domain.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public class Account {

    private final String accountId;
    private volatile BigDecimal balance;
    private final Currency currency;

    public Account(String accountId, BigDecimal initialBalance, Currency currency) {
        if (accountId == null || accountId.isBlank()) {
            throw new IllegalArgumentException("Account ID must not be blank");
        }
        Objects.requireNonNull(initialBalance, "Initial balance must not be null");
        if (initialBalance.signum() < 0) {
            throw new IllegalArgumentException("Initial balance must not be negative");
        }

        this.accountId = accountId;
        this.balance = initialBalance;
        this.currency = Objects.requireNonNull(currency, "Currency must not be null");
    }

    public String getAccountId() {
        return accountId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public Currency getCurrency() {
        return currency;
    }

    public void credit(BigDecimal amount, Currency transactionCurrency) {
        validateAmount(amount);
        validateCurrency(transactionCurrency);
        balance = balance.add(amount);
    }

    public void debit(BigDecimal amount, Currency transactionCurrency) {
        validateAmount(amount);
        validateCurrency(transactionCurrency);
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Debit exceeds available balance");
        }
        balance = balance.subtract(amount);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidAmountException("Amount must be positive");
        }
    }

    private void validateCurrency(Currency transactionCurrency) {
        if (!currency.equals(transactionCurrency)) {
            throw new CurrencyMismatchException("Transaction currency must match account currency");
        }
    }
}
