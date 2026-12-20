package com.aditya.txntracker.repository;

import com.aditya.txntracker.model.Transaction;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

// JpaSpecificationExecutor gives us findAll(spec, pageable) for the search filters
public interface TransactionRepository
        extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    // used by the "too many transactions" rule
    long countByAccountIdAndCreatedAtAfter(String accountId, LocalDateTime since);
}
