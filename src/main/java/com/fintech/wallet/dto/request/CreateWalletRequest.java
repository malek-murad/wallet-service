package com.fintech.wallet.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateWalletRequest(

		@NotNull @Positive Long customerId

) {
}