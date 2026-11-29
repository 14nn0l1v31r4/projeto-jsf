package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import br.com.boxclube.infrastructure.adapter.out.persistence.entity.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataSubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {
	boolean existsByUserIdAndCatalogIdAndStatusIn(UUID userId, UUID catalogId, Collection<SubscriptionStatus> statuses);

	Optional<SubscriptionEntity> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

	List<SubscriptionEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
}
