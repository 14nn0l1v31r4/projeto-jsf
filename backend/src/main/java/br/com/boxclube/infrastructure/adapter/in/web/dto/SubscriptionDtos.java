package br.com.boxclube.infrastructure.adapter.in.web.dto;

import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutResult;
import br.com.boxclube.application.port.in.GetMySubscriptionUseCase.SubscriptionDetails;
import br.com.boxclube.domain.model.Subscription;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SubscriptionDtos {

	private SubscriptionDtos() {
	}

	public record CheckoutRequest(
			String catalogCode,
			@NotBlank String planCode,
			@NotBlank String billingCycle,
			@NotEmpty List<@NotNull UUID> itemIds,
			String couponCode,
			@NotBlank String paymentMethod
	) {
	}

	public record ChangePlanRequest(
			@NotBlank String newPlanCode,
			@NotBlank String newBillingCycle,
			@NotEmpty List<@NotNull UUID> newItemIds
	) {
	}

	public record CheckoutResponse(
			UUID subscriptionId,
			UUID catalogId,
			String catalogCode,
			UUID invoiceId,
			UUID paymentId,
			String externalTxId,
			String provider,
			String method,
			String status,
			long subtotalCents,
			long discountCents,
			long totalCents,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt
	) {
		public static CheckoutResponse from(CheckoutResult r) {
			return new CheckoutResponse(
					r.subscriptionId(), r.catalogId(), r.catalogCode(), r.invoiceId(), r.paymentId(),
					r.externalTxId(), r.provider(), r.method().name(), r.status().name(),
					r.subtotalCents(), r.discountCents(), r.totalCents(),
					r.qrCode(), r.checkoutUrl(), r.expiresAt());
		}
	}

	public record SubscriptionDetailsResponse(
			UUID id,
			String status,
			String billingCycle,
			CatalogDtos.CatalogResponse catalog,
			CatalogDtos.PlanResponse plan,
			List<CatalogDtos.BoxItemResponse> items,
			Instant currentPeriodStart,
			Instant currentPeriodEnd,
			Instant canceledAt,
			Instant createdAt
	) {
		public static SubscriptionDetailsResponse from(SubscriptionDetails d) {
			Subscription s = d.subscription();
			return new SubscriptionDetailsResponse(
					s.id(),
					s.status().name(),
					s.billingCycle().name(),
					CatalogDtos.CatalogResponse.from(d.catalog()),
					CatalogDtos.PlanResponse.from(d.plan()),
					d.items().stream().map(CatalogDtos.BoxItemResponse::from).toList(),
					s.currentPeriodStart(),
					s.currentPeriodEnd(),
					s.canceledAt(),
					s.createdAt()
			);
		}
	}

	public record SubscriptionStatusResponse(
			UUID id,
			String status,
			Instant canceledAt
	) {
		public static SubscriptionStatusResponse from(Subscription s) {
			return new SubscriptionStatusResponse(s.id(), s.status().name(), s.canceledAt());
		}
	}
}
