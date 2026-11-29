package br.com.boxclube.domain.model;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;

import java.time.Instant;
import java.util.UUID;

public record Payment(
		UUID id,
		UUID invoiceId,
		String idempotencyKey,
		String provider,
		String externalTxId,
		PaymentMethod method,
		long amountCents,
		PaymentStatus status,
		String qrCode,
		String checkoutUrl,
		Instant expiresAt,
		Instant createdAt,
		Instant updatedAt
) {
	public record TransitionResult(Payment payment, boolean changed) {
	}

	public static Payment createPending(
			UUID invoiceId,
			String idempotencyKey,
			String provider,
			String externalTxId,
			PaymentMethod method,
			long amountCents,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt,
			Instant now
	) {
		return new Payment(
				UUID.randomUUID(),
				invoiceId,
				idempotencyKey,
				provider,
				externalTxId,
				method,
				amountCents,
				PaymentStatus.PENDING,
				qrCode,
				checkoutUrl,
				expiresAt,
				now,
				now
		);
	}

	public TransitionResult applyStatusTransition(PaymentStatus targetStatus, Instant now) {
		if (targetStatus == null || targetStatus == PaymentStatus.PENDING) {
			throw new BusinessRuleException("Status alvo de pagamento invalido.");
		}
		if (status == targetStatus) {
			return new TransitionResult(this, false);
		}
		if (status != PaymentStatus.PENDING) {
			throw new BusinessRuleException("Transicao invalida de " + status + " para " + targetStatus);
		}
		Payment updated = new Payment(
				id,
				invoiceId,
				idempotencyKey,
				provider,
				externalTxId,
				method,
				amountCents,
				targetStatus,
				qrCode,
				checkoutUrl,
				expiresAt,
				createdAt,
				now
		);
		return new TransitionResult(updated, true);
	}
}
