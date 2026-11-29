package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.WebhookEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataWebhookEventRepository extends JpaRepository<WebhookEventEntity, UUID> {
	boolean existsByExternalEventId(String externalEventId);
}
