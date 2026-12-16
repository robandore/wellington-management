package com.rod.financialprocessor.config;

import com.rod.financialprocessor.application.port.output.AccountRepository;
import com.rod.financialprocessor.application.port.output.TransactionProcessor;
import com.rod.financialprocessor.application.port.output.TransactionRepository;
import com.rod.financialprocessor.application.service.AccountService;
import com.rod.financialprocessor.application.service.TransactionService;
import com.rod.financialprocessor.infrastructure.concurrency.AsyncTransactionProcessor;
import com.rod.financialprocessor.infrastructure.persistence.memory.InMemoryAccountRepository;
import com.rod.financialprocessor.infrastructure.persistence.memory.InMemoryTransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ApplicationConfiguration {

    @Bean
    AccountRepository accountRepository() {
        return new InMemoryAccountRepository();
    }

    @Bean
    TransactionRepository transactionRepository() {
        return new InMemoryTransactionRepository();
    }

    @Bean(destroyMethod = "close")
    TransactionProcessor transactionProcessor(
            AccountRepository accountRepository,
            @Value("${processor.core-pool-size:2}") int corePoolSize,
            @Value("${processor.maximum-pool-size:4}") int maximumPoolSize,
            @Value("${processor.keep-alive-millis:60000}") long keepAliveMillis,
            @Value("${processor.queue-capacity:100}") int queueCapacity) {
        return new AsyncTransactionProcessor(accountRepository, corePoolSize, maximumPoolSize,
                Duration.ofMillis(keepAliveMillis), queueCapacity);
    }

    @Bean
    AccountService accountService(AccountRepository accountRepository) {
        return new AccountService(accountRepository);
    }

    @Bean
    TransactionService transactionService(TransactionRepository transactionRepository,
                                         TransactionProcessor transactionProcessor) {
        return new TransactionService(transactionRepository, transactionProcessor);
    }
}
