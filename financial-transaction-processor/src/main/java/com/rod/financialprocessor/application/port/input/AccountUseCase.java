package com.rod.financialprocessor.application.port.input;

import com.rod.financialprocessor.domain.model.Account;

import java.math.BigDecimal;
import java.util.Currency;

public interface AccountUseCase {

    Account createAccount(String accountId, BigDecimal initialBalance, Currency currency);

    Account getAccount(String accountId);
}
