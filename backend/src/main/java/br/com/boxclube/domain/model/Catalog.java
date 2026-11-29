package br.com.boxclube.domain.model;

import java.util.UUID;

public record Catalog(
		UUID id,
		String code,
		String name,
		String tagline,
		String description,
		boolean active
) {
}
