package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.SubscriptionRepositoryPort;
import br.com.boxclube.domain.model.Subscription;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataSubscriptionRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaSubscriptionRepositoryAdapter implements SubscriptionRepositoryPort {

	private final SpringDataSubscriptionRepository repository;

	public JpaSubscriptionRepositoryAdapter(SpringDataSubscriptionRepository repository) {
		this.repository = repository;
	}

	@Override
	public boolean existsActiveOrPendingByUserIdAndCatalogId(UUID userId, UUID catalogId) {
		return repository.existsByUserIdAndCatalogIdAndStatusIn(
				userId, catalogId, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.PENDING_PAYMENT));
	}

	@Override
	public Optional<Subscription> findLatestByUserId(UUID userId) {
		return repository.findFirstByUserIdOrderByCreatedAtDesc(userId).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public List<Subscription> findAllByUserId(UUID userId) {
		return repository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
				.map(DomainPersistenceMapper::toDomain)
				.toList();
	}

	@Override
	public Optional<Subscription> findById(UUID id) {
		return repository.findById(id).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Subscription save(Subscription subscription) {
		return DomainPersistenceMapper.toDomain(repository.saveAndFlush(DomainPersistenceMapper.toEntity(subscription)));
	}
}
