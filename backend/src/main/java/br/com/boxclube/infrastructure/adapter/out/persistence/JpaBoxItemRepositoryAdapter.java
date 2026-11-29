package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.BoxItemRepositoryPort;
import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataBoxItemRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
public class JpaBoxItemRepositoryAdapter implements BoxItemRepositoryPort {

	private final SpringDataBoxItemRepository repository;

	public JpaBoxItemRepositoryAdapter(SpringDataBoxItemRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<BoxItem> findAllActive() {
		return repository.findAllByActiveTrueOrderByCategoryAscNameAsc().stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public List<BoxItem> findAllActiveByCatalogId(UUID catalogId) {
		return repository.findAllByCatalogIdAndActiveTrueOrderByCategoryAscNameAsc(catalogId).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public List<BoxItem> findAllActiveByIds(Collection<UUID> ids) {
		if (ids == null || ids.isEmpty()) {
			return List.of();
		}
		return repository.findAllByIdInAndActiveTrue(ids).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public List<BoxItem> findAllByIds(Collection<UUID> ids) {
		if (ids == null || ids.isEmpty()) {
			return List.of();
		}
		return repository.findAllById(ids).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}
}
