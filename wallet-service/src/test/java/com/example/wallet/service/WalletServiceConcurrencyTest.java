package com.example.wallet.service;

import com.example.wallet.TestcontainersConfiguration;
import com.example.wallet.dto.WalletOperationRequest;
import com.example.wallet.dto.WalletOperationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WalletServiceConcurrencyTest {

    private static final UUID EXISTING_WALLET_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private WalletService walletService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetBalance() {
        jdbcTemplate.update("update wallets set balance = 0, version = 0 where id = ?", EXISTING_WALLET_ID);
    }

    @Test
    void shouldHandleConcurrentDepositsWithoutLostUpdates() throws Exception {
        int workers = 25;
        int operationsPerWorker = 20;
        BigDecimal amount = new BigDecimal("1.00");

        ExecutorService executorService = Executors.newFixedThreadPool(workers);

        try {
            var futures = IntStream.range(0, workers * operationsPerWorker)
                    .mapToObj(i -> CompletableFuture.runAsync(() ->
                            walletService.processOperation(new WalletOperationRequest(
                                    EXISTING_WALLET_ID,
                                    WalletOperationType.DEPOSIT,
                                    amount)), executorService))
                    .toList();

            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        } finally {
            executorService.shutdownNow();
        }

        var response = walletService.getBalance(EXISTING_WALLET_ID);
        assertThat(response.balance()).isEqualByComparingTo(amount.multiply(BigDecimal.valueOf(workers * operationsPerWorker)));
    }
}

