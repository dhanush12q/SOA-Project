package com.wallet.soa.wallet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.soa.wallet.controller.WalletController;
import com.wallet.soa.wallet.dto.DepositRequest;
import com.wallet.soa.wallet.dto.WalletResponse;
import com.wallet.soa.wallet.dto.WithdrawRequest;
import com.wallet.soa.wallet.service.WalletService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WalletController.class)
@Tag("security")
@Tag("wallet")
class WalletSecurityControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WalletService walletService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void testAccessOwnWalletReturns200() throws Exception {
        WalletResponse wallet = WalletResponse.builder()
                .id(2L)
                .userId(2L)
                .balance(new BigDecimal("10000.00"))
                .currency("INR")
                .status(com.wallet.soa.wallet.model.WalletStatus.ACTIVE)
                .build();
        when(walletService.getWalletById(2L)).thenReturn(wallet);

        mockMvc.perform(get("/api/wallets/2")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "ROLE_USER"))
                .andExpect(status().isOk());
    }

    @Test
    void testAccessAnotherUsersWalletReturns403Forbidden() throws Exception {
        WalletResponse wallet = WalletResponse.builder()
                .id(1L)
                .userId(1L) // Belongs to user 1
                .balance(new BigDecimal("50000.00"))
                .currency("INR")
                .status(com.wallet.soa.wallet.model.WalletStatus.ACTIVE)
                .build();
        when(walletService.getWalletById(1L)).thenReturn(wallet);

        // User 2 (Alice) attempts to access Wallet 1 (Admin) -> Expect 403 Forbidden
        mockMvc.perform(get("/api/wallets/1")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "ROLE_USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUnauthenticatedWalletAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/wallets/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testAdminCanAccessAnyWallet() throws Exception {
        WalletResponse wallet = WalletResponse.builder()
                .id(2L)
                .userId(2L)
                .balance(new BigDecimal("10000.00"))
                .currency("INR")
                .status(com.wallet.soa.wallet.model.WalletStatus.ACTIVE)
                .build();
        when(walletService.getWalletById(2L)).thenReturn(wallet);

        // Admin (Role ADMIN) can access user 2's wallet
        mockMvc.perform(get("/api/wallets/2")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ROLE_ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void testNonAdminCallingGetAllWalletsReturns403() throws Exception {
        mockMvc.perform(get("/api/wallets/all")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "ROLE_USER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/wallets")
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "ROLE_USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testAdminCallingGetAllWalletsReturns200() throws Exception {
        when(walletService.getAllWallets()).thenReturn(List.of());

        mockMvc.perform(get("/api/wallets/all")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ROLE_ADMIN"))
                .andExpect(status().isOk());
    }
}
