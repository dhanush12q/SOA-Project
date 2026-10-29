package com.wallet.soa.wallet.controller;

import com.wallet.soa.wallet.dto.*;
import com.wallet.soa.wallet.model.WalletTransaction;
import com.wallet.soa.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallet Engine", description = "Endpoints for wallet balance, deposits, withdrawals, and ledger reconciliation")
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    @Operation(summary = "Create wallet", description = "Creates a new digital wallet for a user")
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody WalletRequest request) {
        WalletResponse response = walletService.createWallet(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** GET /api/wallets/my — current user's wallet */
    @GetMapping("/my")
    @Operation(summary = "Get my wallet", description = "Retrieves the wallet for the currently authenticated user")
    public ResponseEntity<WalletResponse> getMyWallet(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(walletService.getWalletByUserId(userId));
    }

    /** GET /api/wallets/all — admin: list all wallets */
    @GetMapping("/all")
    @Operation(summary = "Admin: List all wallets (alias)", description = "Retrieves all wallets across the system")
    public ResponseEntity<List<WalletResponse>> getAllWalletsAlias(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.getAllWallets());
    }

    @GetMapping("/{walletId}")
    @Operation(summary = "Get wallet by ID", description = "Retrieves wallet details by wallet ID")
    public ResponseEntity<WalletResponse> getWalletById(
            @PathVariable Long walletId,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!isAuthorizedForWallet(walletId, authenticatedUserId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.getWalletById(walletId));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get wallet by User ID", description = "Retrieves wallet details for the given user")
    public ResponseEntity<WalletResponse> getWalletByUserId(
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
        return ResponseEntity.ok(walletService.getWalletByUserId(userId));
    }

    @GetMapping("/{walletId}/balance")
    @Operation(summary = "Get wallet balance", description = "Fetches the current real-time available balance")
    public ResponseEntity<BalanceResponse> getBalance(
            @PathVariable Long walletId,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!isAuthorizedForWallet(walletId, authenticatedUserId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.getBalance(walletId));
    }

    @PostMapping("/{walletId}/deposit")
    @Operation(summary = "Deposit funds", description = "Adds funds to wallet balance safely")
    public ResponseEntity<WalletResponse> deposit(
            @PathVariable Long walletId,
            @Valid @RequestBody DepositRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!isAuthorizedForWallet(walletId, authenticatedUserId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.deposit(walletId, request));
    }

    @PostMapping("/{walletId}/withdraw")
    @Operation(summary = "Withdraw funds", description = "Deducts funds from wallet with non-negative balance validation")
    public ResponseEntity<WalletResponse> withdraw(
            @PathVariable Long walletId,
            @Valid @RequestBody WithdrawRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!isAuthorizedForWallet(walletId, authenticatedUserId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.withdraw(walletId, request));
    }

    @PostMapping("/{walletId}/debit")
    @Operation(summary = "Internal debit", description = "Internal endpoint for transaction transfer orchestration")
    public ResponseEntity<WalletResponse> debit(
            @PathVariable Long walletId,
            @Valid @RequestBody DebitCreditRequest request
    ) {
        return ResponseEntity.ok(walletService.debit(walletId, request));
    }

    @PostMapping("/{walletId}/credit")
    @Operation(summary = "Internal credit", description = "Internal endpoint for transaction transfer orchestration")
    public ResponseEntity<WalletResponse> credit(
            @PathVariable Long walletId,
            @Valid @RequestBody DebitCreditRequest request
    ) {
        return ResponseEntity.ok(walletService.credit(walletId, request));
    }

    @GetMapping("/{walletId}/history")
    @Operation(summary = "Transaction history", description = "Lists recent wallet balance mutations")
    public ResponseEntity<List<WalletTransaction>> getTransactionHistory(
            @PathVariable Long walletId,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!isAuthorizedForWallet(walletId, authenticatedUserId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.getTransactionHistory(walletId));
    }

    @GetMapping
    @Operation(summary = "Admin: List all wallets", description = "Retrieves all wallets across the system")
    public ResponseEntity<List<WalletResponse>> getAllWallets(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(walletService.getAllWallets());
    }

    private boolean isAuthorizedForWallet(Long walletId, Long authenticatedUserId, String role) {
        if (role != null && role.contains("ADMIN")) {
            return true;
        }
        if (authenticatedUserId == null) {
            return false;
        }
        try {
            WalletResponse wallet = walletService.getWalletById(walletId);
            return wallet.getUserId().equals(authenticatedUserId);
        } catch (Exception e) {
            return false;
        }
    }
}
