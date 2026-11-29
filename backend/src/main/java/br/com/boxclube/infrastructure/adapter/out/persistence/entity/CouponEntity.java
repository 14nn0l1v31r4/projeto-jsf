package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "coupons")
public class CouponEntity {

	@Id
	private UUID id;

	@Column(nullable = false, unique = true, length = 40)
	private String code;

	@Column(name = "discount_percent", nullable = false)
	private int discountPercent;

	@Column(name = "max_uses", nullable = false)
	private int maxUses;

	@Column(name = "used_count", nullable = false)
	private int usedCount;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(nullable = false)
	private boolean active;

	protected CouponEntity() {
	}

	public CouponEntity(UUID id, String code, int discountPercent, int maxUses, int usedCount, Instant expiresAt, boolean active) {
		this.id = id;
		this.code = code;
		this.discountPercent = discountPercent;
		this.maxUses = maxUses;
		this.usedCount = usedCount;
		this.expiresAt = expiresAt;
		this.active = active;
	}

	public UUID getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public int getDiscountPercent() {
		return discountPercent;
	}

	public int getMaxUses() {
		return maxUses;
	}

	public int getUsedCount() {
		return usedCount;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public boolean isActive() {
		return active;
	}
}
