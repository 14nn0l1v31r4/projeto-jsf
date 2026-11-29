package br.com.boxclube.application;

import br.com.boxclube.application.port.out.BoxItemRepositoryPort;
import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.CatalogRepositoryPort;
import br.com.boxclube.application.port.out.PlanRepositoryPort;
import br.com.boxclube.application.service.CatalogApplicationService;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Plan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogApplicationServiceTest {

	@Mock
	private CatalogRepositoryPort catalogRepository;
	@Mock
	private PlanRepositoryPort planRepository;
	@Mock
	private BoxItemRepositoryPort itemRepository;
	@Mock
	private CatalogAndStatusCachePort cachePort;

	private CatalogApplicationService service;
	private final Catalog studio = new Catalog(UUID.randomUUID(), "DESK_STUDIO", "Desk & Studio", "tag", "desc", true);

	@BeforeEach
	void setUp() {
		service = new CatalogApplicationService(catalogRepository, planRepository, itemRepository, cachePort);
	}

	@Test
	void shouldReturnCachedCatalogsPlansAndItemsWithoutHittingRepositories() {
		List<Catalog> catalogs = List.of(studio);
		List<Plan> plans = List.of(new Plan(UUID.randomUUID(), "ESSENTIAL", "Essencial", "d", 5990L, 61098L, 2, true));
		List<BoxItem> items = List.of(new BoxItem(UUID.randomUUID(), studio.id(), "DSK-1", "Caderno", "PAPELARIA", "d", true));
		when(cachePort.getActiveCatalogs()).thenReturn(Optional.of(catalogs));
		when(cachePort.getActivePlans()).thenReturn(Optional.of(plans));
		when(cachePort.getActiveItems()).thenReturn(Optional.of(items));

		assertThat(service.listActiveCatalogs()).isEqualTo(catalogs);
		assertThat(service.listActivePlans()).isEqualTo(plans);
		assertThat(service.listActiveItems(null)).isEqualTo(items);
		verifyNoInteractions(catalogRepository, planRepository, itemRepository);
	}

	@Test
	void shouldLoadAndCacheCatalogsPlansItemsAndFilterByCatalogCode() {
		List<Catalog> catalogs = List.of(studio);
		List<Plan> plans = List.of(new Plan(UUID.randomUUID(), "SIGNATURE", "Clube", "d", 9990L, 101898L, 4, true));
		List<BoxItem> items = List.of(new BoxItem(UUID.randomUUID(), studio.id(), "DSK-1", "Caderno", "PAPELARIA", "d", true));

		when(cachePort.getActiveCatalogs()).thenReturn(Optional.empty());
		when(catalogRepository.findAllActive()).thenReturn(catalogs);
		when(cachePort.getActivePlans()).thenReturn(Optional.empty());
		when(planRepository.findAllActive()).thenReturn(plans);
		when(cachePort.getActiveItems()).thenReturn(Optional.empty());
		when(itemRepository.findAllActive()).thenReturn(items);

		assertThat(service.listActiveCatalogs()).isEqualTo(catalogs);
		assertThat(service.listActivePlans()).isEqualTo(plans);
		assertThat(service.listActiveItems(" ")).isEqualTo(items);
		verify(cachePort).putActiveCatalogs(catalogs);
		verify(cachePort).putActivePlans(plans);
		verify(cachePort).putActiveItems(items);

		when(catalogRepository.findByCode("DESK_STUDIO")).thenReturn(Optional.of(studio));
		when(itemRepository.findAllActiveByCatalogId(studio.id())).thenReturn(items);
		assertThat(service.listActiveItems("desk_studio")).isEqualTo(items);

		when(catalogRepository.findByCode("MISSING")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.listActiveItems("missing"))
				.isInstanceOf(ResourceNotFoundException.class);
	}
}
