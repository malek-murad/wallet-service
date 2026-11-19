package com.fintech.wallet.repository;

import com.fintech.wallet.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT w
			FROM Wallet w
			WHERE w.id = :walletId
			""")
	Optional<Wallet> findByIdForUpdate(Long walletId);
}