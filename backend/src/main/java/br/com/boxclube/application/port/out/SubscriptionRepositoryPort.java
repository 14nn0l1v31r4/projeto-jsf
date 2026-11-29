package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepositoryPort {
	boolean existsActiveOrPendingByUserIdAndCatalogId(UUID userId, UUID catalogId);

	Optional<Subscription> findLatestByUserId(UUID userId);

	List<Subscription> findAllByUserId(UUID userId);

	Optional<Subscription> findById(UUID id);

	Subscription save(Subscription subscription);
}
