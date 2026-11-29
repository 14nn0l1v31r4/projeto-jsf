package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Invoice;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepositoryPort {
	Optional<Invoice> findById(UUID id);

	List<Invoice> findOpenBySubscriptionId(UUID subscriptionId);

	Invoice save(Invoice invoice);
}
