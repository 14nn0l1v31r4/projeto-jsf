package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.enums.BillingCycle;

import java.util.List;
import java.util.UUID;

public interface ChangeSubscriptionPlanUseCase {
	record ChangePlanCommand(
			UUID userId,
			UUID subscriptionId,
			String newPlanCode,
			BillingCycle newBillingCycle,
			List<UUID> newItemIds
	) {
	}

	GetMySubscriptionUseCase.SubscriptionDetails changePlan(ChangePlanCommand command);
}
