package com.rod.financialprocessor.api.exception;

import com.rod.financialprocessor.api.dto.ErrorResponse;
import com.rod.financialprocessor.application.exception.AccountNotFoundException;
import com.rod.financialprocessor.application.exception.AccountConflictException;
import com.rod.financialprocessor.application.exception.TransactionConflictException;
import com.rod.financialprocessor.application.exception.TransactionNotFoundException;
import com.rod.financialprocessor.domain.exception.CurrencyMismatchException;
import com.rod.financialprocessor.domain.exception.InsufficientFundsException;
import com.rod.financialprocessor.domain.exception.InvalidAmountException;
import com.rod.financialprocessor.domain.exception.InvalidTransactionStateException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.concurrent.RejectedExecutionException;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            ConstraintViolationException.class, InvalidAmountException.class, IllegalArgumentException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({AccountNotFoundException.class, TransactionNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({AccountConflictException.class, TransactionConflictException.class,
            InvalidTransactionStateException.class})
    public ResponseEntity<ErrorResponse> handleConflict(RuntimeException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({InsufficientFundsException.class, CurrencyMismatchException.class})
    public ResponseEntity<ErrorResponse> handleDomainRuleViolation(RuntimeException exception) {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
    }

    @ExceptionHandler(RejectedExecutionException.class)
    public ResponseEntity<ErrorResponse> handleQueueRejection(RejectedExecutionException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Transaction processing queue is full");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), status.getReasonPhrase(),
                message == null || message.isBlank() ? status.getReasonPhrase() : message, Instant.now()));
    }
}
