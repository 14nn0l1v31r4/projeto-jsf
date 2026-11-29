package br.com.boxclube.infrastructure.adapter.in.web.dto;

import br.com.boxclube.domain.model.Payment;

import java.time.Instant;
import java.util.UUID;

public final class PaymentDtos {

	private PaymentDtos() {
	}

	public record PaymentResponse(
			UUID id,
			UUID invoiceId,
			String provider,
			String externalTxId,
			String method,
			long amountCents,
			String status,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt,
			Instant createdAt,
			Instant updatedAt
	) {
		public static PaymentResponse from(Payment p) {
			return new PaymentResponse(
					p.id(), p.invoiceId(), p.provider(), p.externalTxId(),
					p.method().name(), p.amountCents(), p.status().name(),
					p.qrCode(), p.checkoutUrl(), p.expiresAt(), p.createdAt(), p.updatedAt());
		}
	}
}
