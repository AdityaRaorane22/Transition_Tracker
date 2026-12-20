package com.aditya.txntracker.dto;

import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// all filters are optional, null means "don't filter on this"
public record TransactionSearchCriteria(
        String accountId,
        TransactionType type,
        TransactionStatus status,
        Boolean flagged,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        LocalDateTime from,
        LocalDateTime to
) {
}
