package com.rod.financialprocessor.application.service;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.domain.model.Account;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AccountServiceTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final Currency USD = Currency.getInstance("USD");

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountService accountService = new AccountService(accountRepository);

    @Test
    void createsAndPersistsAccount() {
        Account account = accountService.createAccount(ACCOUNT_ID, new BigDecimal("100.00"), USD);

        assertThat(account.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        assertThat(account.getCurrency()).isEqualTo(USD);
        verify(accountRepository).save(account);
    }
}
