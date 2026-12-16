package com.rod.financialprocessor.infrastructure.concurrency;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.application.port.output.TransactionProcessor;
import com.rod.financialprocessor.domain.exception.CurrencyMismatchException;
import com.rod.financialprocessor.domain.exception.InsufficientFundsException;
import com.rod.financialprocessor.domain.model.Account;
import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionStatus;
import com.rod.financialprocessor.domain.model.TransactionType;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AsyncTransactionProcessor implements TransactionProcessor, AutoCloseable {

    private static final String THREAD_NAME_PREFIX = "financial-transaction-worker-";
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(30);
    private static final Logger LOGGER = Logger.getLogger(AsyncTransactionProcessor.class.getName());

    private final AccountRepository accountRepository;
    private final ConcurrentHashMap<String, AccountLock> accountLocks = new ConcurrentHashMap<>();
    private final ThreadPoolExecutor executor;

    public AsyncTransactionProcessor(AccountRepository accountRepository, int corePoolSize, int maximumPoolSize,
                                     Duration keepAlive, int queueCapacity) {
        this.accountRepository = Objects.requireNonNull(accountRepository, "Account repository must not be null");
        Objects.requireNonNull(keepAlive, "Keep-alive duration must not be null");
        if (corePoolSize <= 0 || maximumPoolSize < corePoolSize || keepAlive.isNegative() || queueCapacity <= 0) {
            throw new IllegalArgumentException("Invalid transaction processor pool configuration");
        }

        this.executor = new ThreadPoolExecutor(corePoolSize, maximumPoolSize, keepAlive.toMillis(),
                TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(queueCapacity), namedThreadFactory(),
                new ThreadPoolExecutor.AbortPolicy());
    }

    @Override
    public void submit(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction must not be null");
        try {
            executor.execute(new TransactionTask(transaction));
        } catch (RejectedExecutionException exception) {
            failIfPending(transaction);
            throw exception;
        }
    }

    private void process(Transaction transaction) {
        String accountId = transaction.getAccountId();
        AccountLock accountLock = accountLocks.compute(accountId, (ignored, existing) -> {
            AccountLock lock = existing == null ? new AccountLock() : existing;
            lock.users++;
            return lock;
        });
        accountLock.lock.lock();
        boolean processingStarted = false;
        try {
            transaction.transitionTo(TransactionStatus.PROCESSING);
            processingStarted = true;

            Optional<Account> account = accountRepository.findById(transaction.getAccountId());
            if (account.isEmpty()) {
                transaction.transitionTo(TransactionStatus.REJECTED);
                return;
            }

            Account target = account.get();
            if (transaction.getType() == TransactionType.CREDIT) {
                target.credit(transaction.getAmount(), transaction.getCurrency());
            } else {
                target.debit(transaction.getAmount(), transaction.getCurrency());
            }
            transaction.transitionTo(TransactionStatus.COMPLETED);
        } catch (InsufficientFundsException | CurrencyMismatchException exception) {
            if (transaction.getStatus() == TransactionStatus.PROCESSING) {
                transaction.transitionTo(TransactionStatus.REJECTED);
            }
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Failed to process transaction " + transaction.getTransactionId()
                    + " for account " + transaction.getAccountId(), exception);
            if (processingStarted && transaction.getStatus() == TransactionStatus.PROCESSING) {
                transaction.transitionTo(TransactionStatus.FAILED);
            }
        } finally {
            accountLock.lock.unlock();
            accountLocks.computeIfPresent(accountId, (ignored, current) -> {
                if (current == accountLock && --current.users == 0) {
                    return null;
                }
                return current;
            });
        }
    }

    private void failIfPending(Transaction transaction) {
        if (transaction.getStatus() == TransactionStatus.PENDING) {
            transaction.transitionTo(TransactionStatus.FAILED);
        }
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                List<Runnable> queuedTasks = executor.shutdownNow();
                for (Runnable queuedTask : queuedTasks) {
                    if (queuedTask instanceof TransactionTask task) {
                        failIfPending(task.transaction());
                    }
                }
            }
        } catch (InterruptedException exception) {
            List<Runnable> queuedTasks = executor.shutdownNow();
            for (Runnable queuedTask : queuedTasks) {
                if (queuedTask instanceof TransactionTask task) {
                    failIfPending(task.transaction());
                }
            }
            Thread.currentThread().interrupt();
        }
    }

    private ThreadFactory namedThreadFactory() {
        AtomicInteger threadNumber = new AtomicInteger();
        return task -> new Thread(task, THREAD_NAME_PREFIX + threadNumber.incrementAndGet());
    }

    private static final class AccountLock {
        private final ReentrantLock lock = new ReentrantLock();
        // Updated only inside accountLocks.compute/computeIfPresent for this account.
        private int users;
    }

    private final class TransactionTask implements Runnable {

        private final Transaction transaction;

        private TransactionTask(Transaction transaction) {
            this.transaction = transaction;
        }

        @Override
        public void run() {
            process(transaction);
        }

        private Transaction transaction() {
            return transaction;
        }
    }
}
