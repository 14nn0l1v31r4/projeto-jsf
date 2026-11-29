package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import br.com.boxclube.domain.model.enums.InvoiceStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class InvoiceEntity {

	@Id
	private UUID id;

	@Column(name = "subscription_id", nullable = false)
	private UUID subscriptionId;

	@Column(name = "coupon_id")
	private UUID couponId;

	@Column(name = "subtotal_cents", nullable = false)
	private long subtotalCents;

	@Column(name = "discount_cents", nullable = false)
	private long discountCents;

	@Column(name = "total_cents", nullable = false)
	private long totalCents;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private InvoiceStatus status;

	@Column(name = "due_at", nullable = false)
	private Instant dueAt;

	@Column(name = "paid_at")
	private Instant paidAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected InvoiceEntity() {
	}

	public InvoiceEntity(UUID id, UUID subscriptionId, UUID couponId, long subtotalCents, long discountCents,
			long totalCents, InvoiceStatus status, Instant dueAt, Instant paidAt, Instant createdAt) {
		this.id = id;
		this.subscriptionId = subscriptionId;
		this.couponId = couponId;
		this.subtotalCents = subtotalCents;
		this.discountCents = discountCents;
		this.totalCents = totalCents;
		this.status = status;
		this.dueAt = dueAt;
		this.paidAt = paidAt;
		this.createdAt = createdAt;
	}

	public UUID getId() {
		return id;
	}

	public UUID getSubscriptionId() {
		return subscriptionId;
	}

	public UUID getCouponId() {
		return couponId;
	}

	public long getSubtotalCents() {
		return subtotalCents;
	}

	public long getDiscountCents() {
		return discountCents;
	}

	public long getTotalCents() {
		return totalCents;
	}

	public InvoiceStatus getStatus() {
		return status;
	}

	public Instant getDueAt() {
		return dueAt;
	}

	public Instant getPaidAt() {
		return paidAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
