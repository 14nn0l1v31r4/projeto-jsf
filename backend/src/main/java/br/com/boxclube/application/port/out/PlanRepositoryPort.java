package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Plan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepositoryPort {
	List<Plan> findAllActive();

	Optional<Plan> findByCode(String code);

	Optional<Plan> findById(UUID id);
}
