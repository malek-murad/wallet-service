package com.fintech.wallet.exception;

public class WalletBlockedException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public WalletBlockedException() {
		super("Wallet is blocked");
	}
}