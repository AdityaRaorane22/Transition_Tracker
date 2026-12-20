package com.aditya.txntracker.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aditya.txntracker.dto.TransactionRequest;
import com.aditya.txntracker.dto.TransactionSearchCriteria;
import com.aditya.txntracker.exception.TransactionNotFoundException;
import com.aditya.txntracker.model.Transaction;
import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import com.aditya.txntracker.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// only loads the web layer, the service is mocked so no database is needed
@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService service;

    private Transaction sample() {
        Transaction t = new Transaction();
        t.setId(1L);
        t.setReferenceNo("TXN-TEST0001");
        t.setAccountId("ACC1001");
        t.setAmount(new BigDecimal("1500.50"));
        t.setCurrency("INR");
        t.setType(TransactionType.DEBIT);
        t.setStatus(TransactionStatus.PENDING);
        t.setCreatedAt(LocalDateTime.of(2026, 12, 21, 10, 0));
        return t;
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        TransactionRequest req = new TransactionRequest("ACC1001", new BigDecimal("1500.50"),
                "INR", TransactionType.DEBIT, null, "groceries");
        when(service.create(any(TransactionRequest.class))).thenReturn(sample());

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/transactions/1")))
                .andExpect(jsonPath("$.referenceNo").value("TXN-TEST0001"));
    }

    @Test
    void createWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        // negative amount and lowercase currency
        TransactionRequest bad = new TransactionRequest("ACC1001", new BigDecimal("-5"),
                "inr", TransactionType.DEBIT, null, null);

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists())
                .andExpect(jsonPath("$.fieldErrors.currency").exists());
    }

    @Test
    void createWithUnknownTypeReturns400() throws Exception {
        String json = "{\"accountId\":\"ACC1\",\"amount\":10,\"currency\":\"INR\",\"type\":\"BANANA\"}";

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getByIdReturnsTransaction() throws Exception {
        when(service.getById(1L)).thenReturn(sample());

        mockMvc.perform(get("/api/transactions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value("ACC1001"))
                .andExpect(jsonPath("$.flagged").value(false));
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        when(service.getById(99L)).thenThrow(new TransactionNotFoundException(99L));

        mockMvc.perform(get("/api/transactions/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transaction not found with id 99"));
    }

    @Test
    void searchReturnsPagedResults() throws Exception {
        when(service.search(any(TransactionSearchCriteria.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sample())));

        mockMvc.perform(get("/api/transactions")
                        .param("accountId", "ACC1001")
                        .param("type", "DEBIT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].referenceNo").value("TXN-TEST0001"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void searchWithBadEnumParamReturns400() throws Exception {
        mockMvc.perform(get("/api/transactions").param("type", "BANANA"))
                .andExpect(status().isBadRequest());
    }
}
