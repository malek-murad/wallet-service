package com.fintech.wallet.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(

		@NotNull @DecimalMin(value = "0.01") BigDecimal amount,

		@NotBlank String destinationAccount

) {
}