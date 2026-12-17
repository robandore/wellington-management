package com.rod.financialprocessor;

import java.math.BigDecimal;
import java.util.Currency;

public final class TestConstants {

    public static final String TRANSACTION_ID = "tx-1";
    public static final String TRANSACTION_ID_2 = "tx-2";
    public static final String ACCOUNT_ID = "account-1";
    public static final String ACCOUNT_ID_2 = "account-2";
    public static final Currency USD = Currency.getInstance("USD");
    public static final BigDecimal AMOUNT_100 = new BigDecimal("100.00");

    private TestConstants() {
    }
}
