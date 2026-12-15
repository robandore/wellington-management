package com.rod.financialprocessor.infrastructure.persistence.memory;

import com.rod.financialprocessor.domain.model.Account;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryAccountRepositoryTest {

    private static final Currency USD = Currency.getInstance("USD");

    private final InMemoryAccountRepository repository = new InMemoryAccountRepository();

    @Test
    void savesAndRetrievesAccount() {
        Account account = new Account("account-1", new BigDecimal("100.00"), USD);

        repository.save(account);

        assertThat(repository.findById("account-1")).containsSame(account);
    }

    @Test
    void returnsEmptyForMissingAccount() {
        assertThat(repository.findById("missing-account")).isEmpty();
    }

    @Test
    void supportsConcurrentAccountInsertion() {
        int insertionCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(insertionCount);
        CountDownLatch ready = new CountDownLatch(insertionCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Account> accounts = new ArrayList<>();
        List<Future<?>> insertions = new ArrayList<>();

        for (int i = 0; i < insertionCount; i++) {
            Account account = new Account("shared-account", BigDecimal.valueOf(i), USD);
            accounts.add(account);
            insertions.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                repository.save(account);
                return null;
            }));
        }

        try {
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<?> insertion : insertions) {
                insertion.get(5, TimeUnit.SECONDS);
            }

            assertThat(accounts).contains(repository.findById("shared-account").orElseThrow());
        } catch (Exception exception) {
            throw new AssertionError("Concurrent account insertion did not complete", exception);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
