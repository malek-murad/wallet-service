package com.fintech.wallet.exception;

public class IdempotencyConflictException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public IdempotencyConflictException() {
		super("Idempotency key has already been used for a different request");
	}
}