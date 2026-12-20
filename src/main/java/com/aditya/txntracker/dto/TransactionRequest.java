package com.aditya.txntracker.dto;

import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

// what the client sends when creating a transaction
public record TransactionRequest(

        @NotBlank(message = "accountId is required")
        @Size(max = 30, message = "accountId can be at most 30 characters")
        String accountId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "amount can have at most 13 digits and 2 decimals")
        BigDecimal amount,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3 letter code like INR")
        String currency,

        @NotNull(message = "type is required (CREDIT or DEBIT)")
        TransactionType type,

        // optional, we default to PENDING if it is missing
        TransactionStatus status,

        @Size(max = 255, message = "description can be at most 255 characters")
        String description
) {
}
