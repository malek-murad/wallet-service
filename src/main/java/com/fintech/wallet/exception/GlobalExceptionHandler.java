package com.fintech.wallet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(WalletNotFoundException.class)
	public ResponseEntity<Map<String, Object>> handleWalletNotFound(WalletNotFoundException exception) {

		return buildResponse(HttpStatus.NOT_FOUND, "Wallet Not Found", exception.getMessage());
	}

	@ExceptionHandler(InsufficientBalanceException.class)
	public ResponseEntity<Map<String, Object>> handleInsufficientBalance(InsufficientBalanceException exception) {

		return buildResponse(HttpStatus.CONFLICT, "Insufficient Balance", exception.getMessage());
	}

	@ExceptionHandler(WalletBlockedException.class)
	public ResponseEntity<Map<String, Object>> handleWalletBlocked(WalletBlockedException exception) {

		return buildResponse(HttpStatus.CONFLICT, "Wallet Blocked", exception.getMessage());
	}

	@ExceptionHandler(IdempotencyConflictException.class)
	public ResponseEntity<Map<String, Object>> handleIdempotencyConflict(IdempotencyConflictException exception) {

		return buildResponse(HttpStatus.CONFLICT, "Idempotency Conflict", exception.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException exception) {

		String message = exception.getBindingResult().getFieldErrors().stream().findFirst()
				.map(error -> error.getField() + ": " + error.getDefaultMessage()).orElse("Invalid request");

		return buildResponse(HttpStatus.BAD_REQUEST, "Validation Error", message);
	}

	private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String error, String message) {

		Map<String, Object> response = Map.of("timestamp", LocalDateTime.now(), "status", status.value(), "error",
				error, "message", message);

		return ResponseEntity.status(status).body(response);
	}
}