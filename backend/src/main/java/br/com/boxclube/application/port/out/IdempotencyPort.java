package br.com.boxclube.application.port.out;

import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutResult;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyPort {
	Optional<CheckoutResult> findCheckoutResult(UUID userId, String idempotencyKey);

	void saveCheckoutResult(UUID userId, String idempotencyKey, CheckoutResult result);

	boolean tryAcquireLock(UUID userId, String idempotencyKey);

	void releaseLock(UUID userId, String idempotencyKey);
}
