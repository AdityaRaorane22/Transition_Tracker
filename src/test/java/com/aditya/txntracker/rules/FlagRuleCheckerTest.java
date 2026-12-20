package com.aditya.txntracker.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aditya.txntracker.model.Transaction;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlagRuleCheckerTest {

    private FlagRuleChecker checker;

    @BeforeEach
    void setUp() {
        // limit 100000, flag at 5 txns inside a 10 minute window
        checker = new FlagRuleChecker(new BigDecimal("100000"), 5, 10);
    }

    private Transaction txnWithAmount(String amount) {
        Transaction t = new Transaction();
        t.setAmount(new BigDecimal(amount));
        return t;
    }

    @Test
    void normalTransactionIsNotFlagged() {
        List<String> reasons = checker.check(txnWithAmount("1250.75"), 0);
        assertTrue(reasons.isEmpty());
    }

    @Test
    void amountAtTheLimitIsFlagged() {
        // 100000 is also a round number, so we just check the limit reason is there
        List<String> reasons = checker.check(txnWithAmount("100000.00"), 0);
        assertTrue(reasons.stream().anyMatch(r -> r.contains("limit")));
    }

    @Test
    void burstOfTransactionsIsFlagged() {
        List<String> reasons = checker.check(txnWithAmount("500.00"), 5);
        assertEquals(1, reasons.size());
        assertTrue(reasons.get(0).contains("last 10 minutes"));
    }

    @Test
    void justBelowBurstThresholdIsNotFlagged() {
        assertTrue(checker.check(txnWithAmount("500.00"), 4).isEmpty());
    }

    @Test
    void largeRoundAmountIsFlagged() {
        List<String> reasons = checker.check(txnWithAmount("60000.00"), 0);
        assertEquals(List.of("Large round amount"), reasons);
    }

    @Test
    void largeButNotRoundAmountIsNotFlagged() {
        assertTrue(checker.check(txnWithAmount("60500.00"), 0).isEmpty());
    }

    @Test
    void smallRoundAmountIsNotFlagged() {
        assertTrue(checker.check(txnWithAmount("10000.00"), 0).isEmpty());
    }

    @Test
    void multipleRulesGiveMultipleReasons() {
        // above limit + round + burst
        List<String> reasons = checker.check(txnWithAmount("200000.00"), 7);
        assertEquals(3, reasons.size());
    }
}
