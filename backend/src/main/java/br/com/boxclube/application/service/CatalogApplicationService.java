package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.ListCatalogUseCase;
import br.com.boxclube.application.port.out.BoxItemRepositoryPort;
import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.CatalogRepositoryPort;
import br.com.boxclube.application.port.out.PlanRepositoryPort;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Plan;

import java.util.List;
import java.util.Locale;

public class CatalogApplicationService implements ListCatalogUseCase {

	private final CatalogRepositoryPort catalogRepository;
	private final PlanRepositoryPort planRepository;
	private final BoxItemRepositoryPort itemRepository;
	private final CatalogAndStatusCachePort cachePort;

	public CatalogApplicationService(
			CatalogRepositoryPort catalogRepository,
			PlanRepositoryPort planRepository,
			BoxItemRepositoryPort itemRepository,
			CatalogAndStatusCachePort cachePort
	) {
		this.catalogRepository = catalogRepository;
		this.planRepository = planRepository;
		this.itemRepository = itemRepository;
		this.cachePort = cachePort;
	}

	@Override
	public List<Catalog> listActiveCatalogs() {
		return cachePort.getActiveCatalogs().orElseGet(() -> {
			List<Catalog> catalogs = catalogRepository.findAllActive();
			cachePort.putActiveCatalogs(catalogs);
			return catalogs;
		});
	}

	@Override
	public List<Plan> listActivePlans() {
		return cachePort.getActivePlans().orElseGet(() -> {
			List<Plan> plans = planRepository.findAllActive();
			cachePort.putActivePlans(plans);
			return plans;
		});
	}

	@Override
	public List<BoxItem> listActiveItems(String catalogCode) {
		if (catalogCode != null && !catalogCode.isBlank()) {
			String normalized = catalogCode.trim().toUpperCase(Locale.ROOT);
			Catalog catalog = catalogRepository.findByCode(normalized)
					.orElseThrow(() -> new ResourceNotFoundException("Catalogo nao encontrado: " + normalized));
			return itemRepository.findAllActiveByCatalogId(catalog.id());
		}
		return cachePort.getActiveItems().orElseGet(() -> {
			List<BoxItem> items = itemRepository.findAllActive();
			cachePort.putActiveItems(items);
			return items;
		});
	}
}
