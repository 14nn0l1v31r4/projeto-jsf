package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.Plan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogAndStatusCachePort {
	Optional<List<Catalog>> getActiveCatalogs();

	void putActiveCatalogs(List<Catalog> catalogs);

	Optional<List<Plan>> getActivePlans();

	void putActivePlans(List<Plan> plans);

	Optional<List<BoxItem>> getActiveItems();

	void putActiveItems(List<BoxItem> items);

	Optional<Payment> getPaymentStatus(UUID paymentId);

	void putPaymentStatus(Payment payment);

	void evictPaymentStatus(UUID paymentId);
}
