package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "catalogs")
public class CatalogEntity {

	@Id
	private UUID id;

	@Column(nullable = false, unique = true, length = 40)
	private String code;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 180)
	private String tagline;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(nullable = false)
	private boolean active;

	protected CatalogEntity() {
	}

	public CatalogEntity(UUID id, String code, String name, String tagline, String description, boolean active) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.tagline = tagline;
		this.description = description;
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

	public String getTagline() {
		return tagline;
	}

	public String getDescription() {
		return description;
	}

	public boolean isActive() {
		return active;
	}
}
