package br.com.boxclube.domain.model;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Subscription(
		UUID id,
		UUID userId,
		UUID catalogId,
		UUID planId,
		BillingCycle billingCycle,
		SubscriptionStatus status,
		List<UUID> itemIds,
		Instant currentPeriodStart,
		Instant currentPeriodEnd,
		Instant canceledAt,
		Instant createdAt
) {
	public Subscription {
		if (itemIds == null) {
			itemIds = List.of();
		} else {
			if (itemIds.stream().anyMatch(Objects::isNull)) {
				throw new DomainValidationException("Itens do box nao podem conter valores nulos.");
			}
			itemIds = List.copyOf(itemIds);
		}
	}

	public static Subscription createPending(
			UUID userId,
			Catalog catalog,
			Plan plan,
			BillingCycle cycle,
			List<UUID> itemIds,
			Instant now
	) {
		if (catalog == null || !catalog.active()) {
			throw new BusinessRuleException("Catalogo indisponivel.");
		}
		validatePlanAndItems(plan, itemIds);
		return new Subscription(
				UUID.randomUUID(),
				userId,
				catalog.id(),
				plan.id(),
				cycle,
				SubscriptionStatus.PENDING_PAYMENT,
				List.copyOf(itemIds),
				null,
				null,
				null,
				now
		);
	}

	public Subscription activate(Instant now) {
		if (status != SubscriptionStatus.PENDING_PAYMENT) {
			throw new BusinessRuleException("Apenas assinaturas pendentes podem ser ativadas.");
		}
		long periodDays = billingCycle == BillingCycle.ANNUAL ? 365L : 30L;
		return new Subscription(
				id,
				userId,
				catalogId,
				planId,
				billingCycle,
				SubscriptionStatus.ACTIVE,
				itemIds,
				now,
				now.plus(periodDays, ChronoUnit.DAYS),
				null,
				createdAt
		);
	}

	public Subscription changePlan(Plan newPlan, BillingCycle newCycle, List<UUID> newItemIds) {
		if (status != SubscriptionStatus.ACTIVE) {
			throw new BusinessRuleException("Apenas assinaturas ativas podem trocar de plano.");
		}
		validatePlanAndItems(newPlan, newItemIds);
		Instant updatedPeriodEnd = currentPeriodEnd;
		if (currentPeriodStart != null && newCycle != billingCycle) {
			long periodDays = newCycle == BillingCycle.ANNUAL ? 365L : 30L;
			updatedPeriodEnd = currentPeriodStart.plus(periodDays, ChronoUnit.DAYS);
		}
		return new Subscription(
				id,
				userId,
				catalogId,
				newPlan.id(),
				newCycle,
				status,
				List.copyOf(newItemIds),
				currentPeriodStart,
				updatedPeriodEnd,
				canceledAt,
				createdAt
		);
	}

	public Subscription cancel(Instant now) {
		if (status != SubscriptionStatus.ACTIVE && status != SubscriptionStatus.PENDING_PAYMENT) {
			throw new BusinessRuleException("Assinatura ja cancelada ou em estado invalido para cancelamento.");
		}
		return new Subscription(
				id,
				userId,
				catalogId,
				planId,
				billingCycle,
				SubscriptionStatus.CANCELED,
				itemIds,
				currentPeriodStart,
				currentPeriodEnd,
				now,
				createdAt
		);
	}

	private static void validatePlanAndItems(Plan plan, List<UUID> itemIds) {
		if (plan == null || !plan.active()) {
			throw new BusinessRuleException("Plano indisponivel.");
		}
		if (itemIds == null || itemIds.isEmpty()) {
			throw new DomainValidationException("Selecione ao menos um item para o box.");
		}
		if (itemIds.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Itens do box nao podem conter valores nulos.");
		}
		if (new HashSet<>(itemIds).size() != itemIds.size()) {
			throw new DomainValidationException("Itens duplicados nao sao permitidos no box.");
		}
		if (itemIds.size() > plan.maxItems()) {
			throw new BusinessRuleException("Quantidade de itens excede a cota maxima do plano: " + plan.maxItems());
		}
	}
}
