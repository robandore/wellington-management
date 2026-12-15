package com.rod.financialprocessor.domain.model;

import com.rod.financialprocessor.domain.exception.CurrencyMismatchException;
import com.rod.financialprocessor.domain.exception.InsufficientFundsException;
import com.rod.financialprocessor.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final Currency USD = Currency.getInstance("USD");

    @Test
    void createsAccountWithInitialBalanceAndCurrency() {
        Account account = new Account(ACCOUNT_ID, new BigDecimal("100.00"), USD);

        assertThat(account.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        assertThat(account.getCurrency()).isEqualTo(USD);
    }

    @Test
    void creditsAndDebitsBalance() {
        Account account = new Account(ACCOUNT_ID, new BigDecimal("100.00"), USD);

        account.credit(new BigDecimal("25.00"), USD);
        account.debit(new BigDecimal("40.00"), USD);

        assertThat(account.getBalance()).isEqualByComparingTo("85.00");
    }

    @Test
    void rejectsDebitThatExceedsBalanceWithoutChangingBalance() {
        Account account = new Account(ACCOUNT_ID, new BigDecimal("10.00"), USD);

        assertThatThrownBy(() -> account.debit(new BigDecimal("10.01"), USD))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(account.getBalance()).isEqualByComparingTo("10.00");
    }

    @Test
    void rejectsNegativeInitialBalance() {
        assertThatThrownBy(() -> new Account(ACCOUNT_ID, new BigDecimal("-0.01"), USD))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullAccountId() {
        assertThatThrownBy(() -> new Account(null, BigDecimal.ZERO, USD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account ID must not be blank");
    }

    @Test
    void rejectsNonPositiveCreditAmount() {
        Account account = new Account(ACCOUNT_ID, BigDecimal.ZERO, USD);

        assertThatThrownBy(() -> account.credit(BigDecimal.ZERO, USD))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsTransactionCurrencyDifferentFromAccountCurrency() {
        Account account = new Account(ACCOUNT_ID, BigDecimal.ZERO, USD);

        assertThatThrownBy(() -> account.credit(BigDecimal.ONE, Currency.getInstance("EUR")))
                .isInstanceOf(CurrencyMismatchException.class);
        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
