package com.example.wallet.controller;

import com.example.wallet.TestcontainersConfiguration;
import com.example.wallet.dto.WalletOperationRequest;
import com.example.wallet.dto.WalletOperationType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WalletControllerIntegrationTest {

    private static final UUID EXISTING_WALLET_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetWallet() {
        jdbcTemplate.update("update wallets set balance = 0, version = 0 where id = ?", EXISTING_WALLET_ID);
    }

    @Test
    void shouldDepositFunds() throws Exception {
        var request = new WalletOperationRequest(EXISTING_WALLET_ID, WalletOperationType.DEPOSIT, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(EXISTING_WALLET_ID.toString())))
                .andExpect(jsonPath("$.balance", is(100.00)));
    }

    @Test
    void shouldWithdrawFundsWhenBalanceIsEnough() throws Exception {
        deposit(new BigDecimal("500.00"));

        var request = new WalletOperationRequest(EXISTING_WALLET_ID, WalletOperationType.WITHDRAW, new BigDecimal("120.00"));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance", is(380.00)));
    }

    @Test
    void shouldReturnConflictWhenInsufficientFunds() throws Exception {
        var request = new WalletOperationRequest(EXISTING_WALLET_ID, WalletOperationType.WITHDRAW, new BigDecimal("10.00"));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("INSUFFICIENT_FUNDS")));
    }

    @Test
    void shouldReturnNotFoundWhenWalletMissing() throws Exception {
        var request = new WalletOperationRequest(UUID.fromString("22222222-2222-2222-2222-222222222222"),
                WalletOperationType.DEPOSIT, new BigDecimal("10.00"));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("WALLET_NOT_FOUND")));
    }

    @Test
    void shouldReturnBadRequestForInvalidPayload() throws Exception {
        String invalidJson = """
                { "walletId": "%s", "operationType": "DEPOSIT" }
                """.formatted(EXISTING_WALLET_ID);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
    }

    @Test
    void shouldReturnCurrentBalance() throws Exception {
        deposit(new BigDecimal("250.00"));

        mockMvc.perform(get("/api/v1/wallets/{walletId}", EXISTING_WALLET_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(EXISTING_WALLET_ID.toString())))
                .andExpect(jsonPath("$.balance", is(250.00)));
    }

    private void deposit(BigDecimal amount) throws Exception {
        var request = new WalletOperationRequest(EXISTING_WALLET_ID, WalletOperationType.DEPOSIT, amount);
        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}

