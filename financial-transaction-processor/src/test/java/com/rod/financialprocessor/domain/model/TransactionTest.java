package com.rod.financialprocessor.domain.model;

import com.rod.financialprocessor.domain.exception.InvalidAmountException;
import com.rod.financialprocessor.domain.exception.InvalidTransactionStateException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    private static final String TRANSACTION_ID = "tx-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final Currency USD = Currency.getInstance("USD");

    @Test
    void createsTransactionWithExpectedAttributes() {
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT,
                BigDecimal.ONE, USD);

        assertThat(transaction.getTransactionId()).isEqualTo(TRANSACTION_ID);
        assertThat(transaction.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(transaction.getType()).isEqualTo(TransactionType.CREDIT);
        assertThat(transaction.getAmount()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(transaction.getCurrency()).isEqualTo(USD);
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.PENDING);
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT,
                new BigDecimal("-1.00"), USD))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsNullTransactionId() {
        assertThatThrownBy(() -> new Transaction(null, ACCOUNT_ID, TransactionType.CREDIT,
                BigDecimal.ONE, USD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Transaction ID must not be blank");
    }

    @Test
    void rejectsNullAccountId() {
        assertThatThrownBy(() -> new Transaction(TRANSACTION_ID, null, TransactionType.CREDIT,
                BigDecimal.ONE, USD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account ID must not be blank");
    }

    @Test
    void supportsValidStateTransitions() {
        for (TransactionStatus terminalStatus : new TransactionStatus[]{
                TransactionStatus.COMPLETED, TransactionStatus.REJECTED, TransactionStatus.FAILED}) {
            Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT,
                    BigDecimal.ONE, USD);

            assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.PENDING);
            transaction.transitionTo(TransactionStatus.PROCESSING);
            transaction.transitionTo(terminalStatus);

            assertThat(transaction.getStatus()).isEqualTo(terminalStatus);
        }
    }

    @Test
    void rejectsInvalidStateTransitionsWithoutChangingStatus() {
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.DEBIT,
                BigDecimal.ONE, USD);

        assertThatThrownBy(() -> transaction.transitionTo(TransactionStatus.COMPLETED))
                .isInstanceOf(InvalidTransactionStateException.class);
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.PENDING);

        transaction.transitionTo(TransactionStatus.PROCESSING);
        transaction.transitionTo(TransactionStatus.REJECTED);
        assertThatThrownBy(() -> transaction.transitionTo(TransactionStatus.FAILED))
                .isInstanceOf(InvalidTransactionStateException.class);
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.REJECTED);
    }
}
