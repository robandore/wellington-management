package com.rod.financialprocessor.infrastructure.concurrency;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.domain.model.Account;
import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionStatus;
import com.rod.financialprocessor.domain.model.TransactionType;
import com.rod.financialprocessor.infrastructure.persistence.memory.InMemoryAccountRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AsyncTransactionProcessorTest {

    private static final String TRANSACTION_ID = "tx-1";
    private static final String TRANSACTION_ID_2 = "tx-2";
    private static final String ACCOUNT_ID = "account-1";
    private static final String ACCOUNT_ID_2 = "account-2";
    private static final Currency USD = Currency.getInstance("USD");
    private static final BigDecimal AMOUNT_100 = new BigDecimal("100.00");

    @Test
    void processesCreditAndCompletesTransactionOnNamedWorker() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        AccountRepository repository = mock(AccountRepository.class);
        AtomicReference<String> workerName = new AtomicReference<>();

        when(repository.findById(ACCOUNT_ID)).thenAnswer(invocation -> {
            workerName.set(Thread.currentThread().getName());
            return Optional.of(account);
        });
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 1)) {
            processor.submit(transaction);
        }

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(account.getBalance()).isEqualByComparingTo("200.00");
        assertThat(workerName.get()).startsWith("financial-transaction-worker-");
    }

    @Test
    void rejectsDebitThatWouldOverdrawAccount() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        repository.save(account);
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.DEBIT, AMOUNT_100.add(BigDecimal.ONE), USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 1)) {
            processor.submit(transaction);
        }

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.REJECTED);
        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
    }

    @Test
    void rejectsCurrencyMismatchWithoutChangingAccountBalance() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        repository.save(account);
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT,
                AMOUNT_100, Currency.getInstance("EUR"));

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 1)) {
            processor.submit(transaction);
        }

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.REJECTED);
        assertThat(account.getBalance()).isEqualByComparingTo(AMOUNT_100);
    }

    @Test
    void rejectsMissingAccountAndContinuesProcessingSubsequentTransactions() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        Account account = new Account(ACCOUNT_ID_2, AMOUNT_100, USD);
        repository.save(account);
        Transaction missingAccount = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction succeeding = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID_2, TransactionType.CREDIT, AMOUNT_100, USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 2)) {
            processor.submit(missingAccount);
            processor.submit(succeeding);
        }

        assertThat(missingAccount.getStatus()).isEqualTo(TransactionStatus.REJECTED);
        assertThat(succeeding.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(account.getBalance()).isEqualByComparingTo("200.00");
    }

    @Test
    void serializesConcurrentDebitsForSameAccount() {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        repository.save(account);
        Transaction first = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.DEBIT, AMOUNT_100, USD);
        Transaction second = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID, TransactionType.DEBIT, AMOUNT_100, USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 2, 2, Duration.ZERO, 2)) {
            processor.submit(first);
            processor.submit(second);
        }

        assertThat(account.getBalance()).isEqualByComparingTo("0.00");
        assertThat(new TransactionStatus[]{first.getStatus(), second.getStatus()})
                .containsExactlyInAnyOrder(TransactionStatus.COMPLETED, TransactionStatus.REJECTED);
    }

    @Test
    void processesDifferentAccountsInParallel() throws InterruptedException {
        Account firstAccount = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        Account secondAccount = new Account(ACCOUNT_ID_2, new BigDecimal("20.00"), USD);
        Map<String, Account> accounts = Map.of(
                firstAccount.getAccountId(), firstAccount,
                secondAccount.getAccountId(), secondAccount);
        AccountRepository repository = mock(AccountRepository.class);
        CountDownLatch bothLookupsStarted = new CountDownLatch(2);
        when(repository.findById(anyString())).thenAnswer(invocation -> {
            bothLookupsStarted.countDown();
            if (!bothLookupsStarted.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Transactions did not reach account lookup concurrently");
            }
            String key = invocation.getArgument(0);
            return Optional.ofNullable(accounts.get(key));
        });
        Transaction first = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction second = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID_2, TransactionType.CREDIT, AMOUNT_100, USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 2, 2, Duration.ZERO, 2)) {
            processor.submit(first);
            processor.submit(second);
            assertThat(bothLookupsStarted.await(5, TimeUnit.SECONDS)).isTrue();
        }

        assertThat(first.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(second.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(firstAccount.getBalance()).isEqualByComparingTo("200.00");
        assertThat(secondAccount.getBalance()).isEqualByComparingTo("120.00");
    }

    @Test
    void marksTransactionFailedWhenQueueIsFull() throws InterruptedException {
        AccountRepository repository = mock(AccountRepository.class);
        CountDownLatch firstTransactionStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstTransaction = new CountDownLatch(1);
        when(repository.findById(anyString())).thenAnswer(invocation -> {
            String accountId = invocation.getArgument(0);
            if (accountId.equals(ACCOUNT_ID)) {
                firstTransactionStarted.countDown();
                if (!releaseFirstTransaction.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to release first transaction");
                }
            }
            return Optional.of(new Account(ACCOUNT_ID, AMOUNT_100, USD));
        });
        Transaction first = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction queued = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID_2, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction rejected = new Transaction("tx-3", "account-3", TransactionType.CREDIT, AMOUNT_100, USD);
        AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 1);

        try {
            processor.submit(first);
            assertThat(firstTransactionStarted.await(5, TimeUnit.SECONDS)).isTrue();
            processor.submit(queued);

            assertThatThrownBy(() -> processor.submit(rejected))
                    .isInstanceOf(RejectedExecutionException.class);
            assertThat(rejected.getStatus()).isEqualTo(TransactionStatus.FAILED);
        } finally {
            releaseFirstTransaction.countDown();
            processor.close();
        }

        assertThat(first.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(queued.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
    }

    @Test
    void isolatesWorkerFailureAndContinuesProcessing() {
        AccountRepository repository = mock(AccountRepository.class);
        Account workingAccount = new Account(ACCOUNT_ID_2, AMOUNT_100, USD);
        when(repository.findById(ACCOUNT_ID)).thenThrow(new IllegalStateException("Repository failure"));
        when(repository.findById(ACCOUNT_ID_2)).thenReturn(Optional.of(workingAccount));
        Transaction failing = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction succeeding = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID_2, TransactionType.CREDIT, AMOUNT_100, USD);

        try (AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 2)) {
            processor.submit(failing);
            processor.submit(succeeding);
        }

        assertThat(failing.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(succeeding.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(workingAccount.getBalance()).isEqualByComparingTo("200.00");
    }

    @Test
    void releasesAccountLockAfterProcessingFailure() throws InterruptedException {
        AccountRepository repository = mock(AccountRepository.class);
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        CountDownLatch firstLookupStarted = new CountDownLatch(1);
        CountDownLatch releaseFailure = new CountDownLatch(1);
        when(repository.findById(ACCOUNT_ID)).thenAnswer(invocation -> {
            firstLookupStarted.countDown();
            if (!releaseFailure.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting to trigger processing failure");
            }
            throw new IllegalStateException("Repository failure");
        }).thenReturn(Optional.of(account));
        Transaction failing = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction succeeding = new Transaction(TRANSACTION_ID_2, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        AsyncTransactionProcessor processor = new AsyncTransactionProcessor(repository, 1, 1, Duration.ZERO, 1);

        try {
            processor.submit(failing);
            assertThat(firstLookupStarted.await(5, TimeUnit.SECONDS)).isTrue();
            processor.submit(succeeding);
        } finally {
            releaseFailure.countDown();
            processor.close();
        }

        assertThat(failing.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(succeeding.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(account.getBalance()).isEqualByComparingTo("200.00");
    }
}
