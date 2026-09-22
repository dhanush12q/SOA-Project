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
    void testSameSourceAndTargetRejection() {
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(1L)
                .targetWalletId(1L)
                .amount(new BigDecimal("100.00"))
                .build();

        assertThrows(IllegalArgumentException.class, () -> transactionService.transfer(request, null));
    }
}
