package com.aditya.txntracker.rules;

import com.aditya.txntracker.model.Transaction;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Simple rule based check for unusual transactions. No ML here, just a few
// thresholds that can be changed from application.properties.
// Note: amounts are compared as-is, there is no currency conversion.
@Component
public class FlagRuleChecker {

    // round amounts above this (multiples of ROUND_STEP) look suspicious
    private static final BigDecimal ROUND_AMOUNT_MIN = new BigDecimal("50000");
    private static final BigDecimal ROUND_STEP = new BigDecimal("10000");

    private final BigDecimal highAmountLimit;
    private final int maxInWindow;
    private final int windowMinutes;

    public FlagRuleChecker(@Value("${txn.rules.high-amount:200000}") BigDecimal highAmountLimit,
                           @Value("${txn.rules.max-in-window:5}") int maxInWindow,
                           @Value("${txn.rules.window-minutes:10}") int windowMinutes) {
        this.highAmountLimit = highAmountLimit;
        this.maxInWindow = maxInWindow;
        this.windowMinutes = windowMinutes;
    }

    // recentCount = how many transactions this account already made in the last windowMinutes
    // returns the reasons it was flagged, empty list means the transaction looks normal
    public List<String> check(Transaction txn, long recentCount) {
        List<String> reasons = new ArrayList<>();
        BigDecimal amount = txn.getAmount();

        // rule 1: single big payment
        if (amount.compareTo(highAmountLimit) >= 0) {
            reasons.add("Amount is at or above the limit of " + highAmountLimit.toPlainString());
        }

        // rule 2: burst of payments from one account
        if (recentCount >= maxInWindow) {
            reasons.add(recentCount + " transactions from this account in the last " + windowMinutes + " minutes");
        }

        // rule 3: large and perfectly round
        if (isLargeRoundAmount(amount)) {
            reasons.add("Large round amount");
        }

        return reasons;
    }

    public int getWindowMinutes() {
        return windowMinutes;
    }

    private boolean isLargeRoundAmount(BigDecimal amount) {
        return amount.compareTo(ROUND_AMOUNT_MIN) >= 0 && amount.remainder(ROUND_STEP).signum() == 0;
    }
}
