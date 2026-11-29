package br.com.boxclube.infrastructure.adapter.in.web.dto;

import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Plan;

import java.util.UUID;

public final class CatalogDtos {

	private CatalogDtos() {
	}

	public record CatalogResponse(
			UUID id,
			String code,
			String name,
			String tagline,
			String description
	) {
		public static CatalogResponse from(Catalog catalog) {
			return new CatalogResponse(
					catalog.id(), catalog.code(), catalog.name(), catalog.tagline(), catalog.description());
		}
	}

	public record PlanResponse(
			UUID id,
			String code,
			String name,
			String description,
			long monthlyPriceCents,
			long annualPriceCents,
			int maxItems
	) {
		public static PlanResponse from(Plan plan) {
			return new PlanResponse(
					plan.id(), plan.code(), plan.name(), plan.description(),
					plan.monthlyPriceCents(), plan.annualPriceCents(), plan.maxItems());
		}
	}

	public record BoxItemResponse(
			UUID id,
			UUID catalogId,
			String sku,
			String name,
			String category,
			String description
	) {
		public static BoxItemResponse from(BoxItem item) {
			return new BoxItemResponse(
					item.id(), item.catalogId(), item.sku(), item.name(), item.category(), item.description());
		}
	}
}
