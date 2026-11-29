package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.InvoiceRepositoryPort;
import br.com.boxclube.domain.model.Invoice;
import br.com.boxclube.domain.model.enums.InvoiceStatus;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataInvoiceRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaInvoiceRepositoryAdapter implements InvoiceRepositoryPort {

	private final SpringDataInvoiceRepository repository;

	public JpaInvoiceRepositoryAdapter(SpringDataInvoiceRepository repository) {
		this.repository = repository;
	}

	@Override
	public Optional<Invoice> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public List<Invoice> findOpenBySubscriptionId(UUID subscriptionId) {
		return repository.findAllBySubscriptionIdAndStatus(subscriptionId, InvoiceStatus.OPEN).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public Invoice save(Invoice invoice) {
		return DomainPersistenceMapper.toDomain(repository.saveAndFlush(DomainPersistenceMapper.toEntity(invoice)));
	}
}
