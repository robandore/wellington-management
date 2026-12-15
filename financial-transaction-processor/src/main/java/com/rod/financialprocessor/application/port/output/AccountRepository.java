package com.rod.financialprocessor.application.port.output;

import com.rod.financialprocessor.domain.model.Account;

import java.util.Optional;

public interface AccountRepository {

    void save(Account account);

    Optional<Account> findById(String accountId);
}
