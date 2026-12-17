package com.rod.financialprocessor.infrastructure.persistence.memory;

import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.rod.financialprocessor.TestConstants.*;
import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTransactionRepositoryTest {

    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();

    @Test
    void savesNewTransaction() {
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);

        assertThat(repository.saveIfAbsent(transaction)).isEmpty();
        assertThat(repository.findById(TRANSACTION_ID)).containsSame(transaction);
    }

    @Test
    void retrievesExistingTransaction() {
        Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        repository.saveIfAbsent(transaction);

        assertThat(repository.findById(TRANSACTION_ID)).containsSame(transaction);
    }

    @Test
    void returnsEmptyForMissingTransaction() {
        assertThat(repository.findById("missing-transaction")).isEmpty();
    }

    @Test
    void preservesOriginalTransactionWhenIdAlreadyExists() {
        Transaction original = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
        Transaction duplicate = new Transaction(TRANSACTION_ID, ACCOUNT_ID_2, TransactionType.DEBIT, new BigDecimal("99.00"), USD);

        assertThat(repository.saveIfAbsent(original)).isEmpty();
        assertThat(repository.saveIfAbsent(duplicate)).containsSame(original);
        assertThat(repository.findById(TRANSACTION_ID)).containsSame(original);
    }

    @Test
    void exactlyOneConcurrentSaveIfAbsentCallInsertsTransaction() {
        int submissionCount = 12;
        ExecutorService executor = Executors.newFixedThreadPool(submissionCount);
        CountDownLatch ready = new CountDownLatch(submissionCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Optional<Transaction>>> submissions = new ArrayList<>();
        List<Transaction> transactions = new ArrayList<>();

        for (int i = 0; i < submissionCount; i++) {
            Transaction transaction = new Transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD);
            transactions.add(transaction);
            submissions.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return repository.saveIfAbsent(transaction);
            }));
        }

        try {
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Optional<Transaction>> results = new ArrayList<>();
            for (Future<Optional<Transaction>> submission : submissions) {
                results.add(submission.get(5, TimeUnit.SECONDS));
            }

            assertThat(results.stream().filter(Optional::isEmpty)).hasSize(1);
            assertThat(repository.findById(TRANSACTION_ID)).isPresent();
            Transaction saved = repository.findById(TRANSACTION_ID).orElseThrow();
            assertThat(transactions).contains(saved);
            assertThat(results.stream().filter(Optional::isPresent)
                    .map(Optional::orElseThrow)).allMatch(existing -> existing == saved);
        } catch (Exception exception) {
            throw new AssertionError("Concurrent transaction insertions did not complete", exception);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
