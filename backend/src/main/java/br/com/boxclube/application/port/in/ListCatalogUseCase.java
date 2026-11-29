package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Plan;

import java.util.List;

public interface ListCatalogUseCase {
	List<Catalog> listActiveCatalogs();

	List<Plan> listActivePlans();

	List<BoxItem> listActiveItems(String catalogCode);
}
