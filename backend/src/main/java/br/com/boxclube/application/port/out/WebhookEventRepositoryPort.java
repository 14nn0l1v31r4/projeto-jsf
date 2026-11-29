package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.WebhookEvent;

public interface WebhookEventRepositoryPort {
	boolean existsByExternalEventId(String externalEventId);

	WebhookEvent save(WebhookEvent event);
}
