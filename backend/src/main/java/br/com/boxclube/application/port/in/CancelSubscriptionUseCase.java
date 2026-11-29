package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.Subscription;

import java.util.UUID;

public interface CancelSubscriptionUseCase {
	Subscription cancel(UUID userId, UUID subscriptionId);
}
