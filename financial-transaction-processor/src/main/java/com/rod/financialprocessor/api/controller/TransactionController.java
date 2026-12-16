package com.rod.financialprocessor.api.controller;

import com.rod.financialprocessor.api.dto.CreateTransactionRequest;
import com.rod.financialprocessor.api.dto.TransactionResponse;
import com.rod.financialprocessor.application.port.input.TransactionUseCase;
import com.rod.financialprocessor.domain.model.Transaction;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Currency;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionUseCase transactionUseCase;

    public TransactionController(TransactionUseCase transactionUseCase) {
        this.transactionUseCase = transactionUseCase;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> submitTransaction(
            @Valid @RequestBody CreateTransactionRequest request) {
        Transaction transaction = transactionUseCase.submitTransaction(request.transactionId(), request.accountId(),
                request.type(), request.amount(), Currency.getInstance(request.currency()));
        return ResponseEntity.accepted().body(toResponse(transaction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable String id) {
        return ResponseEntity.ok(toResponse(transactionUseCase.getTransaction(id)));
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(transaction.getTransactionId(), transaction.getAccountId(),
                transaction.getType(), transaction.getAmount(), transaction.getCurrency().getCurrencyCode(),
                transaction.getStatus());
    }
}
