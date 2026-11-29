package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.PaymentEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataPaymentRepository extends JpaRepository<PaymentEntity, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT p FROM PaymentEntity p WHERE p.externalTxId = :externalTxId")
	Optional<PaymentEntity> findByExternalTxIdForUpdate(@Param("externalTxId") String externalTxId);

	Optional<PaymentEntity> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

	List<PaymentEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

	@Query("SELECT p.userId FROM PaymentEntity p WHERE p.id = :paymentId")
	Optional<UUID> findOwnerUserIdByPaymentId(@Param("paymentId") UUID paymentId);
}
