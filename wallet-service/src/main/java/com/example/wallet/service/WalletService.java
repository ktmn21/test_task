package com.example.wallet.service;

import com.example.wallet.dto.WalletBalanceResponse;
import com.example.wallet.dto.WalletOperationRequest;
import com.example.wallet.dto.WalletOperationType;
import com.example.wallet.entity.Wallet;
import com.example.wallet.exception.InsufficientFundsException;
import com.example.wallet.exception.WalletNotFoundException;
import com.example.wallet.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class WalletService {

    private static final int SCALE = 2;

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Transactional
    public WalletBalanceResponse processOperation(WalletOperationRequest request) {
        Wallet wallet = walletRepository.findByIdForUpdate(request.walletId())
                .orElseThrow(() -> new WalletNotFoundException(request.walletId()));

        BigDecimal amount = normalizeAmount(request.amount());

        if (request.operationType() == WalletOperationType.DEPOSIT) {
            wallet.deposit(amount);
        } else if (request.operationType() == WalletOperationType.WITHDRAW) {
            ensureSufficientFunds(wallet, amount);
            wallet.withdraw(amount);
        } else {
            throw new IllegalArgumentException("Unsupported operation type: " + request.operationType());
        }

        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return toResponse(wallet);
    }

    private void ensureSufficientFunds(Wallet wallet, BigDecimal amount) {
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(wallet.getId(), amount);
        }
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount.scale() > SCALE) {
            throw new IllegalArgumentException("amount supports up to %d decimal places".formatted(SCALE));
        }
        return amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    private WalletBalanceResponse toResponse(Wallet wallet) {
        return new WalletBalanceResponse(wallet.getId(), wallet.getBalance());
    }
}

