package com.fintech.wallet.controller;

import com.fintech.wallet.dto.request.CreateWalletRequest;
import com.fintech.wallet.dto.request.TopUpRequest;
import com.fintech.wallet.dto.request.TransferRequest;
import com.fintech.wallet.dto.response.TransactionResponse;
import com.fintech.wallet.dto.response.TransferResponse;
import com.fintech.wallet.dto.response.WalletResponse;
import com.fintech.wallet.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

	private final WalletService walletService;

	public WalletController(WalletService walletService) {
		this.walletService = walletService;
	}

	@PostMapping
	public WalletResponse createWallet(@Valid @RequestBody CreateWalletRequest request) {

		return walletService.createWallet(request);
	}

	@GetMapping("/{walletId}")
	public WalletResponse getWallet(@PathVariable Long walletId) {

		return walletService.getWallet(walletId);
	}

	@GetMapping("/{walletId}/transactions")
	public List<TransactionResponse> getTransactions(@PathVariable Long walletId) {

		return walletService.getTransactions(walletId);
	}

	@PostMapping("/{walletId}/transfers")
	public TransferResponse transfer(@PathVariable Long walletId, @Valid @RequestBody TransferRequest request,
			@RequestHeader("Idempotency-Key") String idempotencyKey) {

		return walletService.transferFromWallet(walletId, request, idempotencyKey);
	}

	@PostMapping("/{walletId}/top-ups")
	public TransferResponse topUp(@PathVariable Long walletId, @Valid @RequestBody TopUpRequest request,
			@RequestHeader("Idempotency-Key") String idempotencyKey) {

		return walletService.topUpWallet(walletId, request, idempotencyKey);
	}
}