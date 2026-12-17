package com.rod.financialprocessor.infrastructure.persistence.memory;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.application.exception.AccountConflictException;
import com.rod.financialprocessor.domain.model.Account;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAccountRepository implements AccountRepository {

    private final ConcurrentHashMap<String, Account> accounts = new ConcurrentHashMap<>();

    @Override
    public void save(Account account) {
        if (accounts.putIfAbsent(account.getAccountId(), account) != null) {
            throw new AccountConflictException(account.getAccountId());
        }
    }

    @Override
    public Optional<Account> findById(String accountId) {
        return Optional.ofNullable(accounts.get(accountId));
    }
}
