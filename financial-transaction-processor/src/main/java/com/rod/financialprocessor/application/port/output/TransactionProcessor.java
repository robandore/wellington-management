package com.rod.financialprocessor.application.port.output;

import com.rod.financialprocessor.domain.model.Transaction;

public interface TransactionProcessor {

    void submit(Transaction transaction);
}
