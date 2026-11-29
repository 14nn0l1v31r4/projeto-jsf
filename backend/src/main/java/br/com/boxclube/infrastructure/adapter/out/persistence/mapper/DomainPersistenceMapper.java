package br.com.boxclube.infrastructure.adapter.out.persistence.mapper;

import br.com.boxclube.domain.model.*;
import br.com.boxclube.infrastructure.adapter.out.persistence.entity.*;

public final class DomainPersistenceMapper {

	private DomainPersistenceMapper() {
	}

	public static User toDomain(UserEntity e) {
		return new User(e.getId(), e.getName(), e.getEmail(), e.getPasswordHash(), e.getCpf(), e.getCreatedAt());
	}

	public static UserEntity toEntity(User u) {
		return new UserEntity(u.id(), u.name(), u.email(), u.passwordHash(), u.cpf(), u.createdAt());
	}

	public static Catalog toDomain(CatalogEntity e) {
		return new Catalog(e.getId(), e.getCode(), e.getName(), e.getTagline(), e.getDescription(), e.isActive());
	}

	public static Plan toDomain(PlanEntity e) {
		return new Plan(e.getId(), e.getCode(), e.getName(), e.getDescription(),
				e.getMonthlyPriceCents(), e.getAnnualPriceCents(), e.getMaxItems(), e.isActive());
	}

	public static BoxItem toDomain(BoxItemEntity e) {
		return new BoxItem(e.getId(), e.getCatalogId(), e.getSku(), e.getName(), e.getCategory(), e.getDescription(), e.isActive());
	}

	public static Coupon toDomain(CouponEntity e) {
		return new Coupon(e.getId(), e.getCode(), e.getDiscountPercent(), e.getMaxUses(),
				e.getUsedCount(), e.getExpiresAt(), e.isActive());
	}

	public static CouponEntity toEntity(Coupon c) {
		return new CouponEntity(c.id(), c.code(), c.discountPercent(), c.maxUses(),
				c.usedCount(), c.expiresAt(), c.active());
	}

	public static Subscription toDomain(SubscriptionEntity e) {
		return new Subscription(e.getId(), e.getUserId(), e.getCatalogId(), e.getPlanId(), e.getBillingCycle(),
				e.getStatus(), e.getItemIds(), e.getCurrentPeriodStart(), e.getCurrentPeriodEnd(),
				e.getCanceledAt(), e.getCreatedAt());
	}

	public static SubscriptionEntity toEntity(Subscription s) {
		return new SubscriptionEntity(s.id(), s.userId(), s.catalogId(), s.planId(), s.billingCycle(),
				s.status(), s.itemIds(), s.currentPeriodStart(), s.currentPeriodEnd(),
				s.canceledAt(), s.createdAt());
	}

	public static Invoice toDomain(InvoiceEntity e) {
		return new Invoice(e.getId(), e.getSubscriptionId(), e.getCouponId(), e.getSubtotalCents(),
				e.getDiscountCents(), e.getTotalCents(), e.getStatus(), e.getDueAt(), e.getPaidAt(), e.getCreatedAt());
	}

	public static InvoiceEntity toEntity(Invoice i) {
		return new InvoiceEntity(i.id(), i.subscriptionId(), i.couponId(), i.subtotalCents(),
				i.discountCents(), i.totalCents(), i.status(), i.dueAt(), i.paidAt(), i.createdAt());
	}

	public static Payment toDomain(PaymentEntity e) {
		return new Payment(e.getId(), e.getInvoiceId(), e.getIdempotencyKey(), e.getProvider(),
				e.getExternalTxId(), e.getMethod(), e.getAmountCents(), e.getStatus(), e.getQrCode(),
				e.getCheckoutUrl(), e.getExpiresAt(), e.getCreatedAt(), e.getUpdatedAt());
	}

	public static PaymentEntity toEntity(Payment p, java.util.UUID userId) {
		return new PaymentEntity(p.id(), userId, p.invoiceId(), p.idempotencyKey(), p.provider(),
				p.externalTxId(), p.method(), p.amountCents(), p.status(), p.qrCode(),
				p.checkoutUrl(), p.expiresAt(), p.createdAt(), p.updatedAt());
	}

	public static WebhookEvent toDomain(WebhookEventEntity e) {
		return new WebhookEvent(e.getId(), e.getExternalEventId(), e.getProvider(), e.getEventType(),
				e.getPayloadJson(), e.getStatus(), e.getAttempts(), e.getProcessedAt(),
				e.getErrorMessage(), e.getCreatedAt());
	}

	public static WebhookEventEntity toEntity(WebhookEvent w) {
		return new WebhookEventEntity(w.id(), w.externalEventId(), w.provider(), w.eventType(),
				w.payloadJson(), w.status(), w.attempts(), w.processedAt(), w.errorMessage(), w.createdAt());
	}
}
