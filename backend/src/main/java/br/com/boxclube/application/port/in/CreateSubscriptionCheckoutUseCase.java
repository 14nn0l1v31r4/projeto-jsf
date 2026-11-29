package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CreateSubscriptionCheckoutUseCase {
	record CheckoutCommand(
			UUID userId,
			String idempotencyKey,
			String catalogCode,
			String planCode,
			BillingCycle billingCycle,
			List<UUID> itemIds,
			String couponCode,
			PaymentMethod paymentMethod
	) {
	}

	record CheckoutResult(
			UUID subscriptionId,
			UUID catalogId,
			String catalogCode,
			UUID invoiceId,
			UUID paymentId,
			String externalTxId,
			String provider,
			PaymentMethod method,
			PaymentStatus status,
			long subtotalCents,
			long discountCents,
			long totalCents,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt
	) {
	}

	CheckoutResult checkout(CheckoutCommand command);
}
