package com.wallet.soa.transaction.controller;

import com.wallet.soa.transaction.dto.TransactionResponse;
import com.wallet.soa.transaction.dto.TransferRequest;
import com.wallet.soa.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions & Transfers", description = "Money transfer orchestration, idempotency checking, and transaction auditing")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    @Operation(summary = "Transfer money", description = "Executes an idempotent money transfer between two wallets with ledger bookkeeping and circuit breaker protection")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest request,
            @Parameter(description = "Unique client-generated idempotency key (e.g. TXN-123456)")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        TransactionResponse response = transactionService.transfer(request, idempotencyKey, authenticatedUserId, role);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** GET /api/transactions/my — current user's transactions */
    @GetMapping("/my")
    @Operation(summary = "Get my transactions", description = "Retrieves all transactions for the currently authenticated user")
    public ResponseEntity<List<TransactionResponse>> getMyTransactions(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(transactionService.getTransactionsByUserId(userId));
    }

    /** GET /api/transactions/all — admin: all transactions */
    @GetMapping("/all")
    @Operation(summary = "Admin: List all transactions", description = "Retrieves complete transaction log across the system")
    public ResponseEntity<List<TransactionResponse>> getAllTransactionsAlias(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(transactionService.getAllTransactions());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID", description = "Retrieves transaction details and status")
    public ResponseEntity<TransactionResponse> getTransactionById(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        TransactionResponse txn = transactionService.getTransactionById(id);
        if (role == null || !role.contains("ADMIN")) {
            boolean isParty = authenticatedUserId != null &&
                    (authenticatedUserId.equals(txn.getSourceUserId()) || authenticatedUserId.equals(txn.getTargetUserId()));
            if (!isParty) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }
        return ResponseEntity.ok(txn);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get user transactions", description = "Retrieves all transfer transactions where the user was sender or recipient")
    public ResponseEntity<List<TransactionResponse>> getTransactionsByUserId(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ((role == null || !role.contains("ADMIN")) && !userId.equals(authenticatedUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(transactionService.getTransactionsByUserId(userId));
    }

    @GetMapping
    @Operation(summary = "Admin: List all transactions", description = "Retrieves complete transaction log across the system")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(transactionService.getAllTransactions());
    }
}
