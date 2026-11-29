package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.PlanRepositoryPort;
import br.com.boxclube.domain.model.Plan;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataPlanRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaPlanRepositoryAdapter implements PlanRepositoryPort {

	private final SpringDataPlanRepository repository;

	public JpaPlanRepositoryAdapter(SpringDataPlanRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<Plan> findAllActive() {
		return repository.findAllByActiveTrueOrderByMonthlyPriceCentsAsc().stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public Optional<Plan> findByCode(String code) {
		return repository.findByCode(code).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Optional<Plan> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}
}
