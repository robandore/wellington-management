package com.rod.financialprocessor.domain.model;

import com.rod.financialprocessor.domain.exception.CurrencyMismatchException;
import com.rod.financialprocessor.domain.exception.InsufficientFundsException;
import com.rod.financialprocessor.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static com.rod.financialprocessor.TestConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    @Test
    void createsAccountWithInitialBalanceAndCurrency() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        assertThat(account.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
        assertThat(account.getCurrency()).isEqualTo(USD);
    }

    @Test
    void creditsAndDebitsBalance() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        account.credit(new BigDecimal("25.00"), USD);
        account.debit(new BigDecimal("40.00"), USD);

        assertThat(account.getBalance()).isEqualByComparingTo("85.00");
    }

    @Test
    void rejectsDebitThatExceedsBalanceWithoutChangingBalance() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        assertThatThrownBy(() -> account.debit(AMOUNT_100.add(BigDecimal.ONE), USD))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
    }

    @Test
    void rejectsNegativeInitialBalance() {
        assertThatThrownBy(() -> new Account(ACCOUNT_ID, new BigDecimal("-0.01"), USD))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullAccountId() {
        assertThatThrownBy(() -> new Account(null, AMOUNT_100, USD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account ID must not be blank");
    }

    @Test
    void rejectsNonPositiveCreditAmount() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        assertThatThrownBy(() -> account.credit(BigDecimal.ZERO, USD))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsTransactionCurrencyDifferentFromAccountCurrency() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        assertThatThrownBy(() -> account.credit(AMOUNT_100, Currency.getInstance("EUR")))
                .isInstanceOf(CurrencyMismatchException.class);
        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
    }
}
