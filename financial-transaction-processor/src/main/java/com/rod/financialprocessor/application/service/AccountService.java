package com.rod.financialprocessor.application.service;

import com.rod.financialprocessor.application.exception.AccountNotFoundException;
import com.rod.financialprocessor.application.port.input.AccountUseCase;
import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.domain.model.Account;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public class AccountService implements AccountUseCase {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = Objects.requireNonNull(accountRepository, "Account repository must not be null");
    }

    @Override
    public Account createAccount(String accountId, BigDecimal initialBalance, Currency currency) {
        Account account = new Account(accountId, initialBalance, currency);
        accountRepository.save(account);
        return account;
    }

    @Override
    public Account getAccount(String accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}
