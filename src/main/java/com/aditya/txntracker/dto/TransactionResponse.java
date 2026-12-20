package com.aditya.txntracker.dto;

import com.aditya.txntracker.model.Transaction;
import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// what we send back, kept separate from the entity so the DB model can change freely
public record TransactionResponse(
        Long id,
        String referenceNo,
        String accountId,
        BigDecimal amount,
        String currency,
        TransactionType type,
        TransactionStatus status,
        String description,
        boolean flagged,
        String flagReason,
        LocalDateTime createdAt
) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getReferenceNo(),
                t.getAccountId(),
                t.getAmount(),
                t.getCurrency(),
                t.getType(),
                t.getStatus(),
                t.getDescription(),
                t.isFlagged(),
                t.getFlagReason(),
                t.getCreatedAt()
        );
    }
}
