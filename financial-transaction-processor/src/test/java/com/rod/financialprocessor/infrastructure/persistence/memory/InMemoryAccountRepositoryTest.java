package com.rod.financialprocessor.infrastructure.persistence.memory;

import com.rod.financialprocessor.application.exception.AccountConflictException;
import com.rod.financialprocessor.domain.model.Account;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.rod.financialprocessor.TestConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryAccountRepositoryTest {

    private final InMemoryAccountRepository repository = new InMemoryAccountRepository();

    @Test
    void savesAndRetrievesAccount() {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);

        repository.save(account);

        assertThat(repository.findById(ACCOUNT_ID)).containsSame(account);
    }

    @Test
    void returnsEmptyForMissingAccount() {
        assertThat(repository.findById("missing-account")).isEmpty();
    }

    @Test
    void rejectsDuplicateAccountIdWithoutReplacingExistingAccount() {
        Account original = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        repository.save(original);

        assertThatThrownBy(() -> repository.save(new Account(ACCOUNT_ID, AMOUNT_100, USD)))
                .isInstanceOf(AccountConflictException.class)
                .hasMessage("Account ID already exists: " + ACCOUNT_ID);

        assertThat(repository.findById(ACCOUNT_ID)).containsSame(original);
    }

    @Test
    void supportsConcurrentAccountInsertion() {
        int insertionCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(insertionCount);
        CountDownLatch ready = new CountDownLatch(insertionCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Account> accounts = new ArrayList<>();
        List<Future<?>> insertions = new ArrayList<>();
        AtomicInteger successfulInsertions = new AtomicInteger();

        for (int i = 0; i < insertionCount; i++) {
            Account account = new Account(ACCOUNT_ID, BigDecimal.valueOf(i), USD);
            accounts.add(account);
            insertions.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    repository.save(account);
                    successfulInsertions.incrementAndGet();
                } catch (AccountConflictException expected) {
                    // Exactly one concurrent insertion wins.
                }
                return null;
            }));
        }

        try {
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<?> insertion : insertions) {
                insertion.get(5, TimeUnit.SECONDS);
            }

            assertThat(successfulInsertions).hasValue(1);
            assertThat(accounts).contains(repository.findById(ACCOUNT_ID).orElseThrow());
        } catch (Exception exception) {
            throw new AssertionError("Concurrent account insertion did not complete", exception);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
