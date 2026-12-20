package com.aditya.txntracker.repository;

import com.aditya.txntracker.dto.TransactionSearchCriteria;
import com.aditya.txntracker.model.Transaction;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

// builds the WHERE clause for search, only adds a condition if that filter was given
public final class TransactionSpecs {

    private TransactionSpecs() {
    }

    public static Specification<Transaction> withFilters(TransactionSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();

            if (c.accountId() != null && !c.accountId().isBlank()) {
                conditions.add(cb.equal(root.get("accountId"), c.accountId().trim()));
            }
            if (c.type() != null) {
                conditions.add(cb.equal(root.get("type"), c.type()));
            }
            if (c.status() != null) {
                conditions.add(cb.equal(root.get("status"), c.status()));
            }
            if (c.flagged() != null) {
                conditions.add(cb.equal(root.get("flagged"), c.flagged()));
            }
            if (c.minAmount() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("amount"), c.minAmount()));
            }
            if (c.maxAmount() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("amount"), c.maxAmount()));
            }
            if (c.from() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("createdAt"), c.from()));
            }
            if (c.to() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("createdAt"), c.to()));
            }

            return cb.and(conditions.toArray(new Predicate[0]));
        };
    }
}
