package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.CatalogRepositoryPort;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataCatalogRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaCatalogRepositoryAdapter implements CatalogRepositoryPort {

	private final SpringDataCatalogRepository repository;

	public JpaCatalogRepositoryAdapter(SpringDataCatalogRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<Catalog> findAllActive() {
		return repository.findAllByActiveTrueOrderByNameAsc().stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public Optional<Catalog> findByCode(String code) {
		return repository.findByCode(code).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Optional<Catalog> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}
}
