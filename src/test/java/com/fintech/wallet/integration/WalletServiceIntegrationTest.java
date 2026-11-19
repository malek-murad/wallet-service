package com.fintech.wallet.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.fintech.wallet.dto.request.CreateWalletRequest;
import com.fintech.wallet.dto.request.TransferRequest;
import com.fintech.wallet.dto.response.TransferResponse;
import com.fintech.wallet.dto.response.WalletResponse;
import com.fintech.wallet.entity.Transaction;
import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.enums.TransactionStatus;
import com.fintech.wallet.enums.TransactionType;
import com.fintech.wallet.enums.WalletStatus;
import com.fintech.wallet.exception.InsufficientBalanceException;
import com.fintech.wallet.exception.WalletBlockedException;
import com.fintech.wallet.repository.TransactionRepository;
import com.fintech.wallet.repository.WalletRepository;
import com.fintech.wallet.service.WalletService;

@SpringBootTest
@ActiveProfiles("test")
class WalletServiceIntegrationTest {

	@Autowired
	private WalletService walletService;

	@Autowired
	private WalletRepository walletRepository;

	@Autowired
	private TransactionRepository transactionRepository;

	@BeforeEach
	void setUp() {

		transactionRepository.deleteAll();
		walletRepository.deleteAll();
	}

	@Test
	void shouldCreateWalletAndPersistItInPostgres() {

		CreateWalletRequest request = new CreateWalletRequest(1001L);

		WalletResponse response = walletService.createWallet(request);

		assertThat(response.walletId()).isNotNull();

		assertThat(response.customerId()).isEqualTo(1001L);

		assertThat(response.balance()).isEqualByComparingTo("0.00");

		assertThat(response.status().name()).isEqualTo("ACTIVE");

		Wallet savedWallet = walletRepository.findById(response.walletId()).orElseThrow();

		assertThat(savedWallet.getCustomerId()).isEqualTo(1001L);

		assertThat(savedWallet.getBalance()).isEqualByComparingTo("0.00");
	}

	@Test
	void shouldTransferMoneyFromWalletAndPersistTransaction() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));

		Wallet savedWallet = walletRepository.save(wallet);

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-ACCOUNT-001");

		TransferResponse response = walletService.transferFromWallet(savedWallet.getId(), request,
				"integration-transfer-001");

		assertThat(response.reference()).isNotBlank();

		assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);

		Wallet updatedWallet = walletRepository.findById(savedWallet.getId()).orElseThrow();

		assertThat(updatedWallet.getBalance()).isEqualByComparingTo("400.00");

		List<Transaction> transactions = transactionRepository.findByWalletIdOrderByCreatedAtDesc(savedWallet.getId());

		assertThat(transactions).hasSize(1);

		Transaction transaction = transactions.get(0);

		assertThat(transaction.getType()).isEqualTo(TransactionType.WALLET_TO_EXTERNAL);

		assertThat(transaction.getAmount()).isEqualByComparingTo("100.00");

		assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);

		assertThat(transaction.getReference()).isEqualTo(response.reference());

		assertThat(transaction.getDestinationAccount()).isEqualTo("EXT-ACCOUNT-001");

		assertThat(transaction.getSourceAccount()).isNull();

		assertThat(transaction.getIdempotencyKey()).isEqualTo("integration-transfer-001");
	}

	@Test
	void shouldRejectTransferWhenWalletHasInsufficientBalance() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("50.00"));

		Wallet savedWallet = walletRepository.save(wallet);

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-ACCOUNT-002");

		assertThatThrownBy(() -> walletService.transferFromWallet(savedWallet.getId(), request,
				"integration-transfer-insufficient-001")).isInstanceOf(InsufficientBalanceException.class);

		Wallet updatedWallet = walletRepository.findById(savedWallet.getId()).orElseThrow();

		assertThat(updatedWallet.getBalance()).isEqualByComparingTo("50.00");

		List<Transaction> transactions = transactionRepository.findByWalletIdOrderByCreatedAtDesc(savedWallet.getId());

		assertThat(transactions).isEmpty();
	}

	@Test
	void shouldRejectTransferWhenWalletIsBlocked() {

		Wallet wallet = Wallet.create(1001L);
		wallet.setBalance(new BigDecimal("500.00"));
		wallet.setStatus(WalletStatus.BLOCKED);

		Wallet savedWallet = walletRepository.save(wallet);

		TransferRequest request = new TransferRequest(new BigDecimal("100.00"), "EXT-ACCOUNT-003");

		assertThatThrownBy(() -> walletService.transferFromWallet(savedWallet.getId(), request,
				"integration-transfer-blocked-001")).isInstanceOf(WalletBlockedException.class);

		Wallet updatedWallet = walletRepository.findById(savedWallet.getId()).orElseThrow();

		assertThat(updatedWallet.getBalance()).isEqualByComparingTo("500.00");

		assertThat(updatedWallet.getStatus()).isEqualTo(WalletStatus.BLOCKED);

		List<Transaction> transactions = transactionRepository.findByWalletIdOrderByCreatedAtDesc(savedWallet.getId());

		assertThat(transactions).isEmpty();
	}

}