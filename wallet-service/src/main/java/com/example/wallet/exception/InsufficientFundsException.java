package com.example.wallet.exception;

import java.math.BigDecimal;
import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID walletId, BigDecimal requestedAmount) {
        super("Wallet %s has insufficient funds for withdrawal of %s".formatted(walletId, requestedAmount));
    }
}

