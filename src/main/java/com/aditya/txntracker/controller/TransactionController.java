package com.aditya.txntracker.controller;

import com.aditya.txntracker.dto.PageResponse;
import com.aditya.txntracker.dto.TransactionRequest;
import com.aditya.txntracker.dto.TransactionResponse;
import com.aditya.txntracker.dto.TransactionSearchCriteria;
import com.aditya.txntracker.model.Transaction;
import com.aditya.txntracker.model.TransactionStatus;
import com.aditya.txntracker.model.TransactionType;
import com.aditya.txntracker.service.TransactionService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private static final int MAX_PAGE_SIZE = 100;

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        Transaction saved = service.create(request);

        // 201 plus a Location header pointing at the new resource
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.getId())
                .toUri();
        return ResponseEntity.created(location).body(TransactionResponse.from(saved));
    }

    @GetMapping("/{id}")
    public TransactionResponse getById(@PathVariable Long id) {
        return TransactionResponse.from(service.getById(id));
    }

    @GetMapping
    public PageResponse<TransactionResponse> search(
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) Boolean flagged,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        TransactionSearchCriteria criteria = new TransactionSearchCriteria(
                accountId, type, status, flagged, minAmount, maxAmount, from, to);

        // keep page/size sane so nobody can ask for a million rows
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<TransactionResponse> result = service.search(criteria, pageable).map(TransactionResponse::from);
        return PageResponse.of(result);
    }
}
