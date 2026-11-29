package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.WebhookEventRepositoryPort;
import br.com.boxclube.domain.model.WebhookEvent;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataWebhookEventRepository;
import org.springframework.stereotype.Component;

@Component
public class JpaWebhookEventRepositoryAdapter implements WebhookEventRepositoryPort {

	private final SpringDataWebhookEventRepository repository;

	public JpaWebhookEventRepositoryAdapter(SpringDataWebhookEventRepository repository) {
		this.repository = repository;
	}

	@Override
	public boolean existsByExternalEventId(String externalEventId) {
		return repository.existsByExternalEventId(externalEventId);
	}

	@Override
	public WebhookEvent save(WebhookEvent event) {
		return DomainPersistenceMapper.toDomain(repository.saveAndFlush(DomainPersistenceMapper.toEntity(event)));
	}
}
