package com.rod.financialprocessor.application.service;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.domain.model.Account;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.rod.financialprocessor.TestConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class AccountServiceTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountService accountService = new AccountService(accountRepository);

    @Test
    void createsAndPersistsAccount() {
        Account account = accountService.createAccount(ACCOUNT_ID, AMOUNT_100, USD);

        assertThat(account.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
        assertThat(account.getCurrency()).isEqualTo(USD);
        verify(accountRepository).save(account);
    }

    @Test
    void retrievesAccountById() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        assertThat(accountService.getAccount(ACCOUNT_ID)).isSameAs(account);
        verify(accountRepository).findById(ACCOUNT_ID);
    }
}
