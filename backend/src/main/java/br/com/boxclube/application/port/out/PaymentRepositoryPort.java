package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepositoryPort {
	Optional<Payment> findById(UUID id);

	Optional<Payment> findByExternalTxId(String externalTxId);

	Optional<Payment> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

	List<Payment> findAllByUserId(UUID userId);

	Optional<UUID> findOwnerUserIdByPaymentId(UUID paymentId);

	Payment save(Payment payment);
}
