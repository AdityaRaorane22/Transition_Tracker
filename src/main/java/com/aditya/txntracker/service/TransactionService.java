package com.aditya.txntracker.service;

import com.aditya.txntracker.dto.TransactionRequest;
import com.aditya.txntracker.dto.TransactionSearchCriteria;
import com.aditya.txntracker.exception.TransactionNotFoundException;
import com.aditya.txntracker.model.Transaction;
import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.repository.TransactionRepository;
import com.aditya.txntracker.repository.TransactionSpecs;
import com.aditya.txntracker.rules.FlagRuleChecker;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository repository;
    private final FlagRuleChecker ruleChecker;

    public TransactionService(TransactionRepository repository, FlagRuleChecker ruleChecker) {
        this.repository = repository;
        this.ruleChecker = ruleChecker;
    }

    @Transactional
    public Transaction create(TransactionRequest req) {
        LocalDateTime now = LocalDateTime.now();

        Transaction txn = new Transaction();
        txn.setReferenceNo(generateReference());
        txn.setAccountId(req.accountId().trim());
        txn.setAmount(req.amount());
        txn.setCurrency(req.currency());
        txn.setType(req.type());
        // new payments start as PENDING unless the client says otherwise
        txn.setStatus(req.status() != null ? req.status() : TransactionStatus.PENDING);
        txn.setDescription(req.description());
        txn.setCreatedAt(now);

        // look at what this account did just before, then run the rules
        long recentCount = repository.countByAccountIdAndCreatedAtAfter(
                txn.getAccountId(), now.minusMinutes(ruleChecker.getWindowMinutes()));
        List<String> reasons = ruleChecker.check(txn, recentCount);

        if (!reasons.isEmpty()) {
            txn.setFlagged(true);
            txn.setFlagReason(String.join("; ", reasons));
            log.warn("Transaction {} flagged: {}", txn.getReferenceNo(), txn.getFlagReason());
        }

        return repository.save(txn);
    }

    @Transactional(readOnly = true)
    public Transaction getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> search(TransactionSearchCriteria criteria, Pageable pageable) {
        if (criteria.minAmount() != null && criteria.maxAmount() != null
                && criteria.minAmount().compareTo(criteria.maxAmount()) > 0) {
            throw new IllegalArgumentException("minAmount cannot be greater than maxAmount");
        }
        if (criteria.from() != null && criteria.to() != null && criteria.from().isAfter(criteria.to())) {
            throw new IllegalArgumentException("'from' cannot be after 'to'");
        }
        return repository.findAll(TransactionSpecs.withFilters(criteria), pageable);
    }

    // TXN- plus 8 chars of a UUID, the unique column in the DB protects us from a clash
    private String generateReference() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
