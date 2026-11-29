package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "plans")
public class PlanEntity {

	@Id
	private UUID id;

	@Column(nullable = false, unique = true, length = 40)
	private String code;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "monthly_price_cents", nullable = false)
	private long monthlyPriceCents;

	@Column(name = "annual_price_cents", nullable = false)
	private long annualPriceCents;

	@Column(name = "max_items", nullable = false)
	private int maxItems;

	@Column(nullable = false)
	private boolean active;

	protected PlanEntity() {
	}

	public PlanEntity(UUID id, String code, String name, String description,
			long monthlyPriceCents, long annualPriceCents, int maxItems, boolean active) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.description = description;
		this.monthlyPriceCents = monthlyPriceCents;
		this.annualPriceCents = annualPriceCents;
		this.maxItems = maxItems;
		this.active = active;
	}

	public UUID getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public long getMonthlyPriceCents() {
		return monthlyPriceCents;
	}

	public long getAnnualPriceCents() {
		return annualPriceCents;
	}

	public int getMaxItems() {
		return maxItems;
	}

	public boolean isActive() {
		return active;
	}
}
