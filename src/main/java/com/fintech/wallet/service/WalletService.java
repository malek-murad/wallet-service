package com.fintech.wallet.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintech.wallet.dto.request.CreateWalletRequest;
import com.fintech.wallet.dto.request.TopUpRequest;
import com.fintech.wallet.dto.request.TransferRequest;
import com.fintech.wallet.dto.response.TransactionResponse;
import com.fintech.wallet.dto.response.TransferResponse;
import com.fintech.wallet.dto.response.WalletResponse;
import com.fintech.wallet.entity.Transaction;
import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.enums.TransactionType;
import com.fintech.wallet.enums.WalletStatus;
import com.fintech.wallet.exception.IdempotencyConflictException;
import com.fintech.wallet.exception.InsufficientBalanceException;
import com.fintech.wallet.exception.WalletBlockedException;
import com.fintech.wallet.exception.WalletNotFoundException;
import com.fintech.wallet.repository.TransactionRepository;
import com.fintech.wallet.repository.WalletRepository;

@Service
public class WalletService {

	private final WalletRepository walletRepository;
	private final TransactionRepository transactionRepository;

	public WalletService(WalletRepository walletRepository, TransactionRepository transactionRepository) {

		this.walletRepository = walletRepository;
		this.transactionRepository = transactionRepository;
	}

	@Transactional
	public WalletResponse createWallet(CreateWalletRequest request) {

		Wallet wallet = Wallet.create(request.customerId());

		Wallet savedWallet = walletRepository.save(wallet);

		return new WalletResponse(savedWallet.getId(), savedWallet.getCustomerId(), savedWallet.getBalance(),
				savedWallet.getStatus());
	}

	@Transactional(readOnly = true)
	public WalletResponse getWallet(Long walletId) {

		Wallet wallet = walletRepository.findById(walletId).orElseThrow(() -> new WalletNotFoundException(walletId));

		return new WalletResponse(wallet.getId(), wallet.getCustomerId(), wallet.getBalance(), wallet.getStatus());
	}

	@Transactional(readOnly = true)
	public List<TransactionResponse> getTransactions(Long walletId) {

		walletRepository.findById(walletId).orElseThrow(() -> new WalletNotFoundException(walletId));

		return transactionRepository.findByWalletIdOrderByCreatedAtDesc(walletId).stream()
				.map(this::toTransactionResponse).toList();
	}

	@Transactional
	public TransferResponse transferFromWallet(Long walletId, TransferRequest request, String idempotencyKey) {

		Wallet wallet = walletRepository.findByIdForUpdate(walletId)
				.orElseThrow(() -> new WalletNotFoundException(walletId));

		Transaction existingTransaction = transactionRepository.findByIdempotencyKey(idempotencyKey).orElse(null);

		if (existingTransaction != null) {

			if (!isSameTransfer(existingTransaction, walletId, request)) {

				throw new IdempotencyConflictException();
			}

			return new TransferResponse(existingTransaction.getReference(), existingTransaction.getStatus());
		}

		validateWallet(wallet);

		if (wallet.getBalance().compareTo(request.amount()) < 0) {

			throw new InsufficientBalanceException();
		}

		wallet.setBalance(wallet.getBalance().subtract(request.amount()));

		Transaction transaction = Transaction.walletToExternal(wallet.getId(), request.amount(),
				request.destinationAccount(), idempotencyKey, generateReference(), LocalDateTime.now());

		transactionRepository.save(transaction);

		return new TransferResponse(transaction.getReference(), transaction.getStatus());
	}

	@Transactional
	public TransferResponse topUpWallet(Long walletId, TopUpRequest request, String idempotencyKey) {

		Wallet wallet = walletRepository.findByIdForUpdate(walletId)
				.orElseThrow(() -> new WalletNotFoundException(walletId));

		Transaction existingTransaction = transactionRepository.findByIdempotencyKey(idempotencyKey).orElse(null);

		if (existingTransaction != null) {

			if (!isSameTopUp(existingTransaction, walletId, request)) {

				throw new IdempotencyConflictException();
			}

			return new TransferResponse(existingTransaction.getReference(), existingTransaction.getStatus());
		}

		validateWallet(wallet);

		wallet.setBalance(wallet.getBalance().add(request.amount()));

		Transaction transaction = Transaction.externalToWallet(wallet.getId(), request.amount(),
				request.sourceAccount(), idempotencyKey, generateReference(), LocalDateTime.now());

		transactionRepository.save(transaction);

		return new TransferResponse(transaction.getReference(), transaction.getStatus());
	}

	private boolean isSameTransfer(Transaction transaction, Long walletId, TransferRequest request) {

		return transaction.getWalletId().equals(walletId) && transaction.getType() == TransactionType.WALLET_TO_EXTERNAL
				&& transaction.getAmount().compareTo(request.amount()) == 0
				&& Objects.equals(transaction.getDestinationAccount(), request.destinationAccount());
	}

	private boolean isSameTopUp(Transaction transaction, Long walletId, TopUpRequest request) {

		return transaction.getWalletId().equals(walletId) && transaction.getType() == TransactionType.EXTERNAL_TO_WALLET
				&& transaction.getAmount().compareTo(request.amount()) == 0
				&& Objects.equals(transaction.getSourceAccount(), request.sourceAccount());
	}

	private TransactionResponse toTransactionResponse(Transaction transaction) {

		return new TransactionResponse(transaction.getId(), transaction.getType(), transaction.getAmount(),
				transaction.getStatus(), transaction.getReference(), transaction.getSourceAccount(),
				transaction.getDestinationAccount(), transaction.getCreatedAt());
	}

	private void validateWallet(Wallet wallet) {

		if (wallet.getStatus() == WalletStatus.BLOCKED) {
			throw new WalletBlockedException();
		}
	}

	private String generateReference() {

		return "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
	}

	public static void main(String[] args) {
		BigDecimal x1 = new BigDecimal(10.000000009002);
		BigDecimal x2 = new BigDecimal(10.000000009003);
		System.out.println(x1.compareTo(x2));
		
	}

}