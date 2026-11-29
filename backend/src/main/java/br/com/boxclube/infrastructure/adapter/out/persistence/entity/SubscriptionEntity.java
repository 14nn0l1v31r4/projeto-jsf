package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
public class SubscriptionEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "catalog_id", nullable = false)
	private UUID catalogId;

	@Column(name = "plan_id", nullable = false)
	private UUID planId;

	@Enumerated(EnumType.STRING)
	@Column(name = "billing_cycle", nullable = false, length = 20)
	private BillingCycle billingCycle;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private SubscriptionStatus status;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "subscription_items", joinColumns = @JoinColumn(name = "subscription_id"))
	@Column(name = "box_item_id", nullable = false)
	private List<UUID> itemIds = new ArrayList<>();

	@Column(name = "current_period_start")
	private Instant currentPeriodStart;

	@Column(name = "current_period_end")
	private Instant currentPeriodEnd;

	@Column(name = "canceled_at")
	private Instant canceledAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected SubscriptionEntity() {
	}

	public SubscriptionEntity(
			UUID id, UUID userId, UUID catalogId, UUID planId, BillingCycle billingCycle, SubscriptionStatus status,
			List<UUID> itemIds, Instant currentPeriodStart, Instant currentPeriodEnd, Instant canceledAt, Instant createdAt) {
		this.id = id;
		this.userId = userId;
		this.catalogId = catalogId;
		this.planId = planId;
		this.billingCycle = billingCycle;
		this.status = status;
		this.itemIds = new ArrayList<>(itemIds);
		this.currentPeriodStart = currentPeriodStart;
		this.currentPeriodEnd = currentPeriodEnd;
		this.canceledAt = canceledAt;
		this.createdAt = createdAt;
	}

	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public UUID getCatalogId() {
		return catalogId;
	}

	public UUID getPlanId() {
		return planId;
	}

	public BillingCycle getBillingCycle() {
		return billingCycle;
	}

	public SubscriptionStatus getStatus() {
		return status;
	}

	public List<UUID> getItemIds() {
		return itemIds;
	}

	public Instant getCurrentPeriodStart() {
		return currentPeriodStart;
	}

	public Instant getCurrentPeriodEnd() {
		return currentPeriodEnd;
	}

	public Instant getCanceledAt() {
		return canceledAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
