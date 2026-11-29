package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.CatalogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataCatalogRepository extends JpaRepository<CatalogEntity, UUID> {
	List<CatalogEntity> findAllByActiveTrueOrderByNameAsc();

	Optional<CatalogEntity> findByCode(String code);
}
