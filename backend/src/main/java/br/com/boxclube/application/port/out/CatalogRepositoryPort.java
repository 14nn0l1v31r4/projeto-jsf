package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogRepositoryPort {
	List<Catalog> findAllActive();

	Optional<Catalog> findByCode(String code);

	Optional<Catalog> findById(UUID id);
}
