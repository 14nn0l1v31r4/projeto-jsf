package br.com.boxclube.domain.model;

import java.util.UUID;

public record BoxItem(
		UUID id,
		UUID catalogId,
		String sku,
		String name,
		String category,
		String description,
		boolean active
) {
}
