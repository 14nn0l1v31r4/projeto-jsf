package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "box_items")
public class BoxItemEntity {

	@Id
	private UUID id;

	@Column(name = "catalog_id", nullable = false)
	private UUID catalogId;

	@Column(nullable = false, unique = true, length = 50)
	private String sku;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(nullable = false, length = 60)
	private String category;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(nullable = false)
	private boolean active;

	protected BoxItemEntity() {
	}

	public BoxItemEntity(UUID id, UUID catalogId, String sku, String name, String category, String description, boolean active) {
		this.id = id;
		this.catalogId = catalogId;
		this.sku = sku;
		this.name = name;
		this.category = category;
		this.description = description;
		this.active = active;
	}

	public UUID getId() {
		return id;
	}

	public UUID getCatalogId() {
		return catalogId;
	}

	public String getSku() {
		return sku;
	}

	public String getName() {
		return name;
	}

	public String getCategory() {
		return category;
	}

	public String getDescription() {
		return description;
	}

	public boolean isActive() {
		return active;
	}
}
