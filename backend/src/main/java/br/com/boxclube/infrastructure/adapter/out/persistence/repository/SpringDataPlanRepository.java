package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.PlanEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataPlanRepository extends JpaRepository<PlanEntity, UUID> {
	List<PlanEntity> findAllByActiveTrueOrderByMonthlyPriceCentsAsc();

	Optional<PlanEntity> findByCode(String code);
}
