package com.fintech.wallet.entity;

import com.fintech.wallet.enums.TransactionStatus;
import com.fintech.wallet.enums.TransactionType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = { @Index(name = "idx_transactions_wallet_id", columnList = "wallet_id") })
public class Transaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "wallet_id", nullable = false)
	private Long walletId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TransactionType type;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TransactionStatus status;

	@Column(nullable = false, unique = true, length = 100)
	private String reference;

	@Column(name = "idempotency_key", length = 100, unique = true)
	private String idempotencyKey;

	@Column(name = "source_account", length = 100)
	private String sourceAccount;

	@Column(name = "destination_account", length = 100)
	private String destinationAccount;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	protected Transaction() {
	}

	public static Transaction walletToExternal(Long walletId, BigDecimal amount, String destinationAccount,
			String idempotencyKey, String reference, LocalDateTime createdAt) {

		Transaction transaction = new Transaction();

		transaction.walletId = walletId;
		transaction.type = TransactionType.WALLET_TO_EXTERNAL;
		transaction.amount = amount;
		transaction.status = TransactionStatus.SUCCESS;
		transaction.reference = reference;
		transaction.idempotencyKey = idempotencyKey;
		transaction.destinationAccount = destinationAccount;
		transaction.createdAt = createdAt;

		return transaction;
	}

	public static Transaction externalToWallet(Long walletId, BigDecimal amount, String sourceAccount,
			String idempotencyKey, String reference, LocalDateTime createdAt) {

		Transaction transaction = new Transaction();

		transaction.walletId = walletId;
		transaction.type = TransactionType.EXTERNAL_TO_WALLET;
		transaction.amount = amount;
		transaction.status = TransactionStatus.SUCCESS;
		transaction.reference = reference;
		transaction.idempotencyKey = idempotencyKey;
		transaction.sourceAccount = sourceAccount;
		transaction.createdAt = createdAt;

		return transaction;
	}

	public Long getId() {
		return id;
	}

	public Long getWalletId() {
		return walletId;
	}

	public void setWalletId(Long walletId) {
		this.walletId = walletId;
	}

	public TransactionType getType() {
		return type;
	}

	public void setType(TransactionType type) {
		this.type = type;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public TransactionStatus getStatus() {
		return status;
	}

	public void setStatus(TransactionStatus status) {
		this.status = status;
	}

	public String getReference() {
		return reference;
	}

	public void setReference(String reference) {
		this.reference = reference;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public void setIdempotencyKey(String idempotencyKey) {
		this.idempotencyKey = idempotencyKey;
	}

	public String getSourceAccount() {
		return sourceAccount;
	}

	public void setSourceAccount(String sourceAccount) {
		this.sourceAccount = sourceAccount;
	}

	public String getDestinationAccount() {
		return destinationAccount;
	}

	public void setDestinationAccount(String destinationAccount) {
		this.destinationAccount = destinationAccount;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}