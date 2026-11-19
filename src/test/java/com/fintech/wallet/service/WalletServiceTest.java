package com.fintech.wallet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintech.wallet.dto.request.CreateWalletRequest;
import com.fintech.wallet.dto.request.TopUpRequest;
import com.fintech.wallet.dto.request.TransferRequest;
import com.fintech.wallet.dto.response.TransferResponse;
import com.fintech.wallet.dto.response.WalletResponse;
import com.fintech.wallet.entity.Transaction;
import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.enums.TransactionStatus;
import com.fintech.wallet.exception.IdempotencyConflictException;
import com.fintech.wallet.exception.InsufficientBalanceException;
import com.fintech.wallet.exception.WalletBlockedException;
import com.fintech.wallet.exception.WalletNotFoundException;
import com.fintech.wallet.repository.TransactionRepository;
import com.fintech.wallet.repository.WalletRepository;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

	@Mock
	private WalletRepository walletRepository;

	@Mock
	private TransactionRepository transactionRepository;

	private WalletService walletService;

	@BeforeEach
	void setUp() {

		walletService = new WalletService(walletRepository, transactionRepository);
	}

	@Test
	void createWallet_shouldCreateWalletWithZeroBalance() {

		CreateWalletRequest request = new CreateWalletRequest(1001L);

		Wallet wallet = Wallet.create(1001L);

		when(walletRepository.save(any(Wallet.class))).thenReturn(wallet);

		WalletResponse response = walletService.createWallet(request);

		assertEquals(1001L, response.customerId());

		assertEquals(BigDecimal.ZERO, response.balance());

		assertEquals(com.fintech.wallet.enums.WalletStatus.ACTIVE, response.status());

		verify(walletRepository).save(any(Wallet.class));
	}

	@Test
	void getWallet_shouldReturnWallet() {

		Wallet wallet = Wallet.create(1001L);

		when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

		WalletResponse response = walletService.getWallet(1L);

		assertEquals(1001L, response.customerId());

		assertEquals(BigDecimal.ZERO, response.balance());

		assertEquals(com.fintech.wallet.enums.WalletStatus.ACTIVE, response.status());
	}

	@Test
	void getWallet_shouldThrowWhenWalletDoesNotExist() {

		when(walletRepository.findById(999L)).thenReturn(Optional.empty());

		assertThrows(WalletNotFoundException.class, () -> walletService.getWallet(999L));
	}

	@Test
	void transferFromWallet_shouldTransferSuccessfully() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-123456");

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("transfer-test-001")).thenReturn(Optional.empty());

		TransferResponse response = walletService.transferFromWallet(1L, request, "transfer-test-001");

		assertEquals(TransactionStatus.SUCCESS, response.status());

		assertEquals(new BigDecimal("400.00"), wallet.getBalance());

		verify(transactionRepository).save(any(Transaction.class));
	}

	@Test
	void transferFromWallet_shouldThrowWhenBalanceIsInsufficient() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("50.00"));

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-123456");

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("transfer-test-002")).thenReturn(Optional.empty());

		assertThrows(InsufficientBalanceException.class,
				() -> walletService.transferFromWallet(1L, request, "transfer-test-002"));

		assertEquals(new BigDecimal("50.00"), wallet.getBalance());

		verify(transactionRepository, never()).save(any(Transaction.class));
	}

	@Test
	void transferFromWallet_shouldThrowWhenWalletIsBlocked() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));
		wallet.setStatus(com.fintech.wallet.enums.WalletStatus.BLOCKED);

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-123456");

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("transfer-test-003")).thenReturn(Optional.empty());

		assertThrows(WalletBlockedException.class,
				() -> walletService.transferFromWallet(1L, request, "transfer-test-003"));

		verify(transactionRepository, never()).save(any(Transaction.class));
	}

	@Test
	void transferFromWallet_shouldReturnExistingTransactionForSameIdempotencyKey() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-123456");

		Transaction existingTransaction = Transaction.walletToExternal(1L, new BigDecimal("100.00"), "EXT-123456",
				"transfer-test-004", "TXN-EXISTING-001", java.time.LocalDateTime.now());

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("transfer-test-004"))
				.thenReturn(Optional.of(existingTransaction));

		TransferResponse response = walletService.transferFromWallet(1L, request, "transfer-test-004");

		assertEquals("TXN-EXISTING-001", response.reference());

		assertEquals(TransactionStatus.SUCCESS, response.status());

		assertEquals(new BigDecimal("500.00"), wallet.getBalance());

		verify(transactionRepository, never()).save(any(Transaction.class));
	}

	@Test
	void transferFromWallet_shouldThrowForDifferentRequestWithSameIdempotencyKey() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		TransferRequest request = new TransferRequest(new BigDecimal("200.00"), "EXT-999999");

		Transaction existingTransaction = Transaction.walletToExternal(1L, new BigDecimal("100.00"), "EXT-123456",
				"transfer-test-005", "TXN-EXISTING-002", java.time.LocalDateTime.now());

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("transfer-test-005"))
				.thenReturn(Optional.of(existingTransaction));

		assertThrows(IdempotencyConflictException.class,
				() -> walletService.transferFromWallet(1L, request, "transfer-test-005"));

		assertEquals(new BigDecimal("500.00"), wallet.getBalance());

		verify(transactionRepository, never()).save(any(Transaction.class));
	}

	@Test
	void topUpWallet_shouldIncreaseBalanceSuccessfully() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		TopUpRequest request = new TopUpRequest(new BigDecimal("200.00"), "BANK-987654");

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("topup-test-001")).thenReturn(Optional.empty());

		TransferResponse response = walletService.topUpWallet(1L, request, "topup-test-001");

		assertEquals(TransactionStatus.SUCCESS, response.status());

		assertEquals(new BigDecimal("700.00"), wallet.getBalance());

		verify(transactionRepository).save(any(Transaction.class));
	}

	@Test
	void topUpWallet_shouldReturnExistingTransactionForSameIdempotencyKey() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		TopUpRequest request = new TopUpRequest(new BigDecimal("200.00"), "BANK-987654");

		Transaction existingTransaction = Transaction.externalToWallet(1L, new BigDecimal("200.00"), "BANK-987654",
				"topup-test-002", "TXN-EXISTING-003", java.time.LocalDateTime.now());

		when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));

		when(transactionRepository.findByIdempotencyKey("topup-test-002")).thenReturn(Optional.of(existingTransaction));

		TransferResponse response = walletService.topUpWallet(1L, request, "topup-test-002");

		assertEquals("TXN-EXISTING-003", response.reference());

		assertEquals(TransactionStatus.SUCCESS, response.status());

		assertEquals(new BigDecimal("500.00"), wallet.getBalance());

		verify(transactionRepository, never()).save(any(Transaction.class));
	}
}