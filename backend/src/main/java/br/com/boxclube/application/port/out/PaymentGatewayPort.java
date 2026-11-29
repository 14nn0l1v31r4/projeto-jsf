package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.enums.PaymentMethod;

import java.time.Instant;
import java.util.UUID;

public interface PaymentGatewayPort {
	record GatewayChargeRequest(
			UUID invoiceId,
			String idempotencyKey,
			long amountCents,
			PaymentMethod method,
			String customerName,
			String customerEmail,
			String customerCpf
	) {
	}

	record GatewayChargeResponse(
			String provider,
			String externalTxId,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt
	) {
	}

	GatewayChargeResponse createCharge(GatewayChargeRequest request);
}
