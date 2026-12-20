package com.aditya.txntracker.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.aditya.txntracker.dto.TransactionRequest;
import com.aditya.txntracker.dto.TransactionSearchCriteria;
import com.aditya.txntracker.exception.TransactionNotFoundException;
import com.aditya.txntracker.model.Transaction;
import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import com.aditya.txntracker.repository.TransactionRepository;
import com.aditya.txntracker.rules.FlagRuleChecker;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        // real rule checker, it has no dependencies so no need to mock it
        FlagRuleChecker checker = new FlagRuleChecker(new BigDecimal("200000"), 5, 10);
        service = new TransactionService(repository, checker);

        // save just returns whatever it was given, like the DB would (minus the id)
        lenient().when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(repository.countByAccountIdAndCreatedAtAfter(anyString(), any(LocalDateTime.class)))
                .thenReturn(0L);
    }

    private TransactionRequest request(String amount) {
        return new TransactionRequest("ACC1001", new BigDecimal(amount), "INR",
                TransactionType.DEBIT, null, "test payment");
    }

    @Test
    void createSetsDefaultsAndDoesNotFlagNormalTransaction() {
        Transaction saved = service.create(request("1500.50"));

        assertTrue(saved.getReferenceNo().startsWith("TXN-"));
        assertEquals(TransactionStatus.PENDING, saved.getStatus());
        assertFalse(saved.isFlagged());
        assertNull(saved.getFlagReason());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void createKeepsStatusIfClientSentOne() {
        TransactionRequest req = new TransactionRequest("ACC1001", new BigDecimal("100.00"), "INR",
                TransactionType.CREDIT, TransactionStatus.COMPLETED, null);

        assertEquals(TransactionStatus.COMPLETED, service.create(req).getStatus());
    }

    @Test
    void createFlagsHighAmount() {
        Transaction saved = service.create(request("250000.50"));

        assertTrue(saved.isFlagged());
        assertTrue(saved.getFlagReason().contains("limit"));
    }

    @Test
    void createFlagsWhenAccountIsTooBusy() {
        when(repository.countByAccountIdAndCreatedAtAfter(anyString(), any(LocalDateTime.class)))
                .thenReturn(5L);

        Transaction saved = service.create(request("200.00"));

        assertTrue(saved.isFlagged());
    }

    @Test
    void createTrimsAccountIdBeforeSaving() {
        TransactionRequest req = new TransactionRequest("  ACC1001  ", new BigDecimal("10.00"), "INR",
                TransactionType.DEBIT, null, null);

        service.create(req);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(captor.capture());
        assertEquals("ACC1001", captor.getValue().getAccountId());
    }

    @Test
    void getByIdReturnsTransaction() {
        Transaction t = new Transaction();
        t.setId(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(t));

        assertEquals(7L, service.getById(7L).getId());
    }

    @Test
    void getByIdThrowsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class, () -> service.getById(99L));
    }

    @Test
    void searchRejectsInvertedAmountRange() {
        TransactionSearchCriteria criteria = new TransactionSearchCriteria(
                null, null, null, null, new BigDecimal("500"), new BigDecimal("100"), null, null);

        assertThrows(IllegalArgumentException.class,
                () -> service.search(criteria, PageRequest.of(0, 10)));
    }

    @Test
    void searchRejectsInvertedDateRange() {
        LocalDateTime now = LocalDateTime.now();
        TransactionSearchCriteria criteria = new TransactionSearchCriteria(
                null, null, null, null, null, null, now, now.minusDays(1));

        assertThrows(IllegalArgumentException.class,
                () -> service.search(criteria, PageRequest.of(0, 10)));
    }
}
