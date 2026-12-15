package com.rod.financialprocessor.application.service;

import com.rod.financialprocessor.application.exception.TransactionNotFoundException;
import com.rod.financialprocessor.application.exception.TransactionConflictException;
import com.rod.financialprocessor.application.port.output.TransactionProcessor;
import com.rod.financialprocessor.application.port.output.TransactionRepository;
import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionStatus;
import com.rod.financialprocessor.domain.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionServiceTest {

    private static final String TRANSACTION_ID = "tx-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final Currency USD = Currency.getInstance("USD");
    private static final BigDecimal AMOUNT = new BigDecimal("25.00");

    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final TransactionProcessor transactionProcessor = mock(TransactionProcessor.class);
    private final TransactionService transactionService = new TransactionService(
            transactionRepository, transactionProcessor);

    @Test
    void createsPersistsAndSubmitsTransaction() {
        Transaction transaction = transactionService.submitTransaction(
                TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD);

        assertThat(transaction.getTransactionId()).isEqualTo(TRANSACTION_ID);
        assertThat(transaction.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(transaction.getType()).isEqualTo(TransactionType.CREDIT);
        assertThat(transaction.getAmount()).isEqualByComparingTo(AMOUNT);
        assertThat(transaction.getCurrency()).isEqualTo(USD);
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.PENDING);
        InOrder order = inOrder(transactionRepository, transactionProcessor);
        order.verify(transactionRepository).saveIfAbsent(transaction);
        order.verify(transactionProcessor).submit(transaction);
    }

    @Test
    void submitsTwoIdenticalRequestsWithSameIdOnlyOnce() {
        Transaction existing = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD);
        when(transactionRepository.saveIfAbsent(any(Transaction.class)))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));

        Transaction firstRequest = transactionService.submitTransaction(
                TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD);
        Transaction duplicateRequest = transactionService.submitTransaction(
                TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, new BigDecimal("25.0"), USD);

        assertThat(firstRequest.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(duplicateRequest).isSameAs(existing);
        verify(transactionProcessor).submit(firstRequest);
        verify(transactionProcessor, times(1)).submit(any());
    }

    @Test
    void rejectsExistingTransactionWhenAccountDiffers() {
        Transaction existing = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD);
        when(transactionRepository.saveIfAbsent(any(Transaction.class))).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> transactionService.submitTransaction(
                TRANSACTION_ID, "account-2", TransactionType.CREDIT, AMOUNT, USD))
                .isInstanceOf(TransactionConflictException.class)
                .hasMessage("Transaction ID already exists with different data: " + TRANSACTION_ID);
        verify(transactionProcessor, never()).submit(any());
    }

    @Test
    void rejectsExistingTransactionWhenAmountDiffers() {
        Transaction existing = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD);
        when(transactionRepository.saveIfAbsent(any(Transaction.class))).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> transactionService.submitTransaction(
                TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, new BigDecimal("26.00"), USD))
                .isInstanceOf(TransactionConflictException.class)
                .hasMessage("Transaction ID already exists with different data: " + TRANSACTION_ID);
        verify(transactionProcessor, never()).submit(any());
    }

    @Test
    void retrievesTransaction() {
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.DEBIT, AMOUNT, USD);
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(transaction));

        assertThat(transactionService.getTransaction(TRANSACTION_ID)).isSameAs(transaction);
        verify(transactionRepository).findById(TRANSACTION_ID);
    }

    @Test
    void throwsWhenTransactionDoesNotExist() {
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.getTransaction(TRANSACTION_ID))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessage("Transaction not found: " + TRANSACTION_ID);
    }

    @Test
    void propagatesProcessorSubmissionFailureAfterPersistence() {
        RuntimeException failure = new RuntimeException("Processor unavailable");
        doThrow(failure).when(transactionProcessor).submit(any());

        assertThatThrownBy(() -> transactionService.submitTransaction(
                TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT, USD))
                .isSameAs(failure);

        InOrder order = inOrder(transactionRepository, transactionProcessor);
        order.verify(transactionRepository).saveIfAbsent(any(Transaction.class));
        order.verify(transactionProcessor).submit(any(Transaction.class));
    }
}
