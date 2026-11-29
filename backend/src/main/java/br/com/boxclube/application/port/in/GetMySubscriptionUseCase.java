package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Plan;
import br.com.boxclube.domain.model.Subscription;

import java.util.List;
import java.util.UUID;

public interface GetMySubscriptionUseCase {
	record SubscriptionDetails(Subscription subscription, Catalog catalog, Plan plan, List<BoxItem> items) {
	}

	SubscriptionDetails getMySubscription(UUID userId);

	List<SubscriptionDetails> listMySubscriptions(UUID userId);
}
