package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.BoxItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SpringDataBoxItemRepository extends JpaRepository<BoxItemEntity, UUID> {
	List<BoxItemEntity> findAllByActiveTrueOrderByCategoryAscNameAsc();

	List<BoxItemEntity> findAllByCatalogIdAndActiveTrueOrderByCategoryAscNameAsc(UUID catalogId);

	List<BoxItemEntity> findAllByIdInAndActiveTrue(Collection<UUID> ids);
}
