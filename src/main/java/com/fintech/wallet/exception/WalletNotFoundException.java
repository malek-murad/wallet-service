package com.fintech.wallet.exception;

public class WalletNotFoundException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public WalletNotFoundException(Long walletId) {
		super("Wallet not found: " + walletId);
	}
}