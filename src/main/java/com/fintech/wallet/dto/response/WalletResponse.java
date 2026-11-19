package com.fintech.wallet.dto.response;

import com.fintech.wallet.enums.WalletStatus;

import java.math.BigDecimal;

public record WalletResponse(Long walletId, Long customerId, BigDecimal balance, WalletStatus status) {
}