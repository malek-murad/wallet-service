package com.fintech.wallet.dto.response;

import com.fintech.wallet.enums.TransactionStatus;
import com.fintech.wallet.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(Long id, TransactionType type, BigDecimal amount, TransactionStatus status,
		String reference, String sourceAccount, String destinationAccount, LocalDateTime createdAt) {
}