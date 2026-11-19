package com.fintech.wallet.dto.response;

import com.fintech.wallet.enums.TransactionStatus;

public record TransferResponse(

		String reference,

		TransactionStatus status

) {
}