package com.rod.financialprocessor.api.controller;

import com.rod.financialprocessor.api.dto.AccountResponse;
import com.rod.financialprocessor.api.dto.CreateAccountRequest;
import com.rod.financialprocessor.application.port.input.AccountUseCase;
import com.rod.financialprocessor.domain.model.Account;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Currency;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountUseCase accountUseCase;

    public AccountController(AccountUseCase accountUseCase) {
        this.accountUseCase = accountUseCase;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        Account account = accountUseCase.createAccount(request.accountId(), request.initialBalance(),
                Currency.getInstance(request.currency()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new AccountResponse(
                account.getAccountId(), account.getBalance(), account.getCurrency().getCurrencyCode()));
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<AccountResponse> getBalance(@PathVariable String accountId) {
        Account account = accountUseCase.getAccount(accountId);
        return ResponseEntity.ok(new AccountResponse(
                account.getAccountId(), account.getBalance(), account.getCurrency().getCurrencyCode()));
    }
}
