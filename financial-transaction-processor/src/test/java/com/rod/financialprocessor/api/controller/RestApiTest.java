package com.rod.financialprocessor.api.controller;

import com.rod.financialprocessor.api.exception.RestExceptionHandler;
import com.rod.financialprocessor.application.exception.AccountConflictException;
import com.rod.financialprocessor.application.exception.TransactionConflictException;
import com.rod.financialprocessor.application.exception.TransactionNotFoundException;
import com.rod.financialprocessor.application.port.input.AccountUseCase;
import com.rod.financialprocessor.application.port.input.TransactionUseCase;
import com.rod.financialprocessor.domain.model.Account;
import com.rod.financialprocessor.domain.model.Transaction;
import com.rod.financialprocessor.domain.model.TransactionStatus;
import com.rod.financialprocessor.domain.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.concurrent.RejectedExecutionException;

import static com.rod.financialprocessor.TestConstants.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AccountController.class, TransactionController.class})
@Import(RestExceptionHandler.class)
class RestApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountUseCase accountUseCase;

    @MockitoBean
    private TransactionUseCase transactionUseCase;

    @Test
    void createsAccount() throws Exception {
        Account account = new Account(ACCOUNT_ID, AMOUNT_100, USD);
        when(accountUseCase.createAccount(ACCOUNT_ID, AMOUNT_100, USD)).thenReturn(account);

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").value(ACCOUNT_ID))
                .andExpect(jsonPath("$.balance").value(100.00))
                .andExpect(jsonPath("$.currency").value(USD.getCurrencyCode()));
    }

    @Test
    void returnsConflictWhenAccountIdAlreadyExists() throws Exception {
        when(accountUseCase.createAccount(ACCOUNT_ID, AMOUNT_100, USD))
                .thenThrow(new AccountConflictException(ACCOUNT_ID));

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(HttpStatus.CONFLICT.value()))
                .andExpect(jsonPath("$.message").value("Account ID already exists: " + ACCOUNT_ID));
    }

    @Test
    void retrievesAccountBalance() throws Exception {
        when(accountUseCase.getAccount(ACCOUNT_ID)).thenReturn(new Account(ACCOUNT_ID, AMOUNT_100, USD));

        mockMvc.perform(get("/api/accounts/{accountId}/balance", ACCOUNT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(ACCOUNT_ID))
                .andExpect(jsonPath("$.balance").value(100.00))
                .andExpect(jsonPath("$.currency").value(USD.getCurrencyCode()));
    }

    @Test
    void returnsNotFoundWhenAccountDoesNotExist() throws Exception {
        when(accountUseCase.getAccount(ACCOUNT_ID))
                .thenThrow(new com.rod.financialprocessor.application.exception.AccountNotFoundException(ACCOUNT_ID));

        mockMvc.perform(get("/api/accounts/{accountId}/balance", ACCOUNT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(HttpStatus.NOT_FOUND.value()))
                .andExpect(jsonPath("$.message").value("Account not found: " + ACCOUNT_ID));
    }

    @Test
    void rejectsInvalidAccountRequestBody() throws Exception {
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":" ","initialBalance":-1,"currency":"US"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()))
                .andExpect(jsonPath("$.error").value(HttpStatus.BAD_REQUEST.getReasonPhrase()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verify(accountUseCase, never()).createAccount(eq(" "), eq(new BigDecimal("-1")), eq(USD));
    }

    @Test
    void submitsTransaction() throws Exception {
        Transaction transaction = transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionStatus.PENDING);
        when(transactionUseCase.submitTransaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD))
                .thenReturn(transaction);

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionBody()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.transactionId").value(TRANSACTION_ID))
                .andExpect(jsonPath("$.status").value(TransactionStatus.PENDING.name()));
    }

    @Test
    void rejectsInvalidTransactionRequestBody() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"transactionId":"%s","accountId":"%s","type":"CREDIT","amount":"%s","currency":"%s"}
                                """.formatted(TRANSACTION_ID, ACCOUNT_ID, BigDecimal.ZERO, USD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verify(transactionUseCase, never()).submitTransaction(eq(TRANSACTION_ID), eq(ACCOUNT_ID),
                eq(TransactionType.CREDIT), eq(BigDecimal.ZERO), eq(USD));
    }

    @Test
    void retrievesTransaction() throws Exception {
        when(transactionUseCase.getTransaction(TRANSACTION_ID))
                .thenReturn(transaction(TRANSACTION_ID, ACCOUNT_ID, TransactionStatus.COMPLETED));

        mockMvc.perform(get("/api/transactions/" + TRANSACTION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(TRANSACTION_ID))
                .andExpect(jsonPath("$.type").value(TransactionType.CREDIT.name()))
                .andExpect(jsonPath("$.status").value(TransactionStatus.COMPLETED.name()));
    }

    @Test
    void returnsNotFoundWhenTransactionDoesNotExist() throws Exception {
        when(transactionUseCase.getTransaction("missing"))
                .thenThrow(new TransactionNotFoundException("missing"));

        mockMvc.perform(get("/api/transactions/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(HttpStatus.NOT_FOUND.value()))
                .andExpect(jsonPath("$.message").value("Transaction not found: missing"));
    }

    @Test
    void returnsConflictWhenTransactionIdHasDifferentRequestData() throws Exception {
        when(transactionUseCase.submitTransaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD))
                .thenThrow(new TransactionConflictException(TRANSACTION_ID));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(HttpStatus.CONFLICT.value()))
                .andExpect(jsonPath("$.message").value(
                        "Transaction ID already exists with different data: " + TRANSACTION_ID));
    }

    @Test
    void returnsServiceUnavailableWhenQueueRejectsTransaction() throws Exception {
        when(transactionUseCase.submitTransaction(TRANSACTION_ID, ACCOUNT_ID, TransactionType.CREDIT, AMOUNT_100, USD))
                .thenThrow(new RejectedExecutionException("Queue full"));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionBody()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(HttpStatus.SERVICE_UNAVAILABLE.value()))
                .andExpect(jsonPath("$.message").value("Transaction processing queue is full"));
    }

    @Test
    void returnsInternalServerErrorForUnexpectedException() throws Exception {
        when(transactionUseCase.getTransaction(TRANSACTION_ID)).thenThrow(new IllegalStateException("database details"));

        mockMvc.perform(get("/api/transactions/" + TRANSACTION_ID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    private static Transaction transaction(String transactionId, String accountId, TransactionStatus status) {
        Transaction transaction = new Transaction(transactionId, accountId, TransactionType.CREDIT, AMOUNT_100, USD);
        if (status != TransactionStatus.PENDING) {
            transaction.transitionTo(TransactionStatus.PROCESSING);
            transaction.transitionTo(status);
        }
        return transaction;
    }

    private static String accountBody() {
        return """
                {"accountId":"%s","initialBalance":"%s","currency":"%s"}
                """.formatted(ACCOUNT_ID, AMOUNT_100, USD);
    }

    private static String transactionBody() {
        return """
                {"transactionId":"%s","accountId":"%s","type":"CREDIT","amount":"%s","currency":"%s"}
                """.formatted(TRANSACTION_ID, ACCOUNT_ID, AMOUNT_100, USD);
    }
}
