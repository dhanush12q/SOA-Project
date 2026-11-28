package com.wallet.soa.transaction;

import com.wallet.soa.transaction.client.LedgerClient;
import com.wallet.soa.transaction.client.NotificationClient;
import com.wallet.soa.transaction.client.WalletClient;
import com.wallet.soa.transaction.dto.TransactionResponse;
import com.wallet.soa.transaction.dto.TransferRequest;
import com.wallet.soa.transaction.dto.WalletDebitCreditDto;
import com.wallet.soa.transaction.dto.WalletDto;
import com.wallet.soa.transaction.model.TransactionStatus;
import com.wallet.soa.transaction.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Tag("unit")
@Tag("transaction")
class TransactionServiceTests {

    @Autowired
    private TransactionService transactionService;

    @MockBean
    private WalletClient walletClient;

    @MockBean
    private LedgerClient ledgerClient;

    @MockBean
    private NotificationClient notificationClient;

    @BeforeEach
    void setupMocks() {
        WalletDto walletA = WalletDto.builder().id(1L).userId(10L).balance(new BigDecimal("10000.00")).currency("INR").status("ACTIVE").build();
        WalletDto walletB = WalletDto.builder().id(2L).userId(20L).balance(new BigDecimal("5000.00")).currency("INR").status("ACTIVE").build();

        when(walletClient.getWalletById(1L)).thenReturn(walletA);
        when(walletClient.getWalletById(2L)).thenReturn(walletB);
        when(walletClient.debit(eq(1L), any(WalletDebitCreditDto.class))).thenReturn(walletA);
        when(walletClient.credit(eq(2L), any(WalletDebitCreditDto.class))).thenReturn(walletB);
        when(ledgerClient.recordDoubleEntry(any())).thenReturn(Map.of("status", "SUCCESS"));
        when(notificationClient.sendNotification(any())).thenReturn(Map.of("status", "SENT"));
    }

    @Test
    @Tag("idempotency")
    void testSuccessfulTransferAndIdempotencyDeduplication() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(2L)
                .amount(new BigDecimal("1000.00"))
                .description("Test transfer")
                .build();

        String idempotencyKey = "TEST-IDEMP-" + System.currentTimeMillis();

        // 1. First execution
        TransactionResponse firstResponse = transactionService.transfer(request, idempotencyKey);
        assertNotNull(firstResponse);
        assertEquals(TransactionStatus.COMPLETED, firstResponse.getStatus());
        assertEquals(0, new BigDecimal("1000.00").compareTo(firstResponse.getAmount()));

        // Verify Feign clients were called once
        verify(walletClient, times(1)).debit(eq(1L), any());
        verify(walletClient, times(1)).credit(eq(2L), any());

        // 2. Second duplicate execution with the same Idempotency-Key
        TransactionResponse duplicateResponse = transactionService.transfer(request, idempotencyKey);
        assertNotNull(duplicateResponse);
        assertEquals(firstResponse.getId(), duplicateResponse.getId());

        // Verify Feign clients were NOT called a second time!
        verify(walletClient, times(1)).debit(eq(1L), any());
        verify(walletClient, times(1)).credit(eq(2L), any());
    }

    @Test
    @Tag("validation")
    void testSameSourceAndTargetRejection() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(1L)
                .amount(new BigDecimal("100.00"))
                .build();

        assertThrows(IllegalArgumentException.class, () -> transactionService.transfer(request, null));
    }

    @Test
    @Tag("validation")
    void testNegativeOrZeroAmountRejection() {
        TransferRequest zeroReq = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(2L)
                .amount(BigDecimal.ZERO)
                .build();
        assertThrows(IllegalArgumentException.class, () -> transactionService.transfer(zeroReq, null));

        TransferRequest negReq = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(2L)
                .amount(new BigDecimal("-50.00"))
                .build();
        assertThrows(IllegalArgumentException.class, () -> transactionService.transfer(negReq, null));
    }

    @Test
    @Tag("security")
    void testUnauthorizedSourceWalletTransferThrowsSecurityException() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L) // Belongs to user 10
                .targetWalletId(2L)
                .amount(new BigDecimal("100.00"))
                .build();

        // User 20 attempts to transfer from wallet 1 (belonging to user 10)
        assertThrows(SecurityException.class, () ->
                transactionService.transfer(request, null, 20L, "ROLE_USER"));
    }

    @Test
    @Tag("security")
    void testAdminCanTransferOnBehalfOfUser() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(2L)
                .amount(new BigDecimal("100.00"))
                .build();

        // Admin can execute transfers
        TransactionResponse response = transactionService.transfer(request, null, 999L, "ROLE_ADMIN");
        assertNotNull(response);
        assertEquals(TransactionStatus.COMPLETED, response.getStatus());
    }

    @Test
    @Tag("fault-tolerance")
    void testTransferWhenCreditFailsTriggersCompensatingRefund() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(2L)
                .amount(new BigDecimal("500.00"))
                .description("Failure compensation test")
                .build();

        // Make credit fail to trigger compensation
        doThrow(new RuntimeException("Credit failed - network error")).when(walletClient).credit(eq(2L), any());

        assertThrows(RuntimeException.class, () -> transactionService.transfer(request, null));

        // Verify compensating refund was issued to source wallet 1
        verify(walletClient, atLeastOnce()).credit(eq(1L), argThat(dto -> dto.getTransactionId().endsWith("-REFUND")));
    }
}
