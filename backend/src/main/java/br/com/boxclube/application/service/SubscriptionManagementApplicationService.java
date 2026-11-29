package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.CancelSubscriptionUseCase;
import br.com.boxclube.application.port.in.ChangeSubscriptionPlanUseCase;
import br.com.boxclube.application.port.in.GetMySubscriptionUseCase;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.ForbiddenAccessException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.*;

import java.time.Clock;
import java.util.*;

public class SubscriptionManagementApplicationService implements
		GetMySubscriptionUseCase,
		ChangeSubscriptionPlanUseCase,
		CancelSubscriptionUseCase {

	private final SubscriptionRepositoryPort subscriptionRepository;
	private final CatalogRepositoryPort catalogRepository;
	private final PlanRepositoryPort planRepository;
	private final BoxItemRepositoryPort itemRepository;
	private final InvoiceRepositoryPort invoiceRepository;
	private final TransactionRunnerPort transactionRunner;
	private final Clock clock;

	public SubscriptionManagementApplicationService(
			SubscriptionRepositoryPort subscriptionRepository,
			CatalogRepositoryPort catalogRepository,
			PlanRepositoryPort planRepository,
			BoxItemRepositoryPort itemRepository,
			InvoiceRepositoryPort invoiceRepository,
			TransactionRunnerPort transactionRunner,
			Clock clock
	) {
		this.subscriptionRepository = subscriptionRepository;
		this.catalogRepository = catalogRepository;
		this.planRepository = planRepository;
		this.itemRepository = itemRepository;
		this.invoiceRepository = invoiceRepository;
		this.transactionRunner = transactionRunner;
		this.clock = clock;
	}

	@Override
	public SubscriptionDetails getMySubscription(UUID userId) {
		Subscription subscription = subscriptionRepository.findLatestByUserId(userId)
				.orElseThrow(() -> new ResourceNotFoundException("Assinatura nao encontrada."));
		return toDetails(subscription);
	}

	@Override
	public List<SubscriptionDetails> listMySubscriptions(UUID userId) {
		return subscriptionRepository.findAllByUserId(userId).stream()
				.map(this::toDetails)
				.toList();
	}

	@Override
	public SubscriptionDetails changePlan(ChangePlanCommand command) {
		return transactionRunner.executeInTransaction(() -> {
			Subscription current = subscriptionRepository.findById(command.subscriptionId())
					.orElseThrow(() -> new ResourceNotFoundException("Assinatura nao encontrada."));
			if (!current.userId().equals(command.userId())) {
				throw new ForbiddenAccessException("Acesso negado a assinatura de outro usuario.");
			}
			String normalizedCode = command.newPlanCode().trim().toUpperCase(Locale.ROOT);
			Plan newPlan = planRepository.findByCode(normalizedCode)
					.orElseThrow(() -> new ResourceNotFoundException("Plano nao encontrado: " + normalizedCode));

			if (command.newItemIds() == null || command.newItemIds().isEmpty()) {
				throw new DomainValidationException("Selecione ao menos um item para o box.");
			}
			if (command.newItemIds().stream().anyMatch(Objects::isNull)) {
				throw new DomainValidationException("Itens do box nao podem conter valores nulos.");
			}
			if (new HashSet<>(command.newItemIds()).size() != command.newItemIds().size()) {
				throw new DomainValidationException("Itens duplicados nao sao permitidos no box.");
			}

			Subscription candidate = current.changePlan(newPlan, command.newBillingCycle(), command.newItemIds());
			List<BoxItem> activeItems = itemRepository.findAllActiveByIds(command.newItemIds());
			if (activeItems.size() != command.newItemIds().size()) {
				throw new ResourceNotFoundException("Um ou mais itens selecionados sao invalidos ou inativos.");
			}
			boolean allMatchCatalog = activeItems.stream().allMatch(item -> current.catalogId().equals(item.catalogId()));
			if (!allMatchCatalog) {
				throw new BusinessRuleException("Todos os itens selecionados devem pertencer ao catalogo da assinatura.");
			}
			Catalog catalog = catalogRepository.findById(current.catalogId())
					.orElseThrow(() -> new ResourceNotFoundException("Catalogo da assinatura nao encontrado."));
			Subscription updated = subscriptionRepository.save(candidate);
			return new SubscriptionDetails(updated, catalog, newPlan, activeItems);
		});
	}

	@Override
	public Subscription cancel(UUID userId, UUID subscriptionId) {
		return transactionRunner.executeInTransaction(() -> {
			Subscription current = subscriptionRepository.findById(subscriptionId)
					.orElseThrow(() -> new ResourceNotFoundException("Assinatura nao encontrada."));
			if (!current.userId().equals(userId)) {
				throw new ForbiddenAccessException("Acesso negado a assinatura de outro usuario.");
			}
			Subscription canceled = subscriptionRepository.save(current.cancel(clock.instant()));
			List<Invoice> openInvoices = invoiceRepository.findOpenBySubscriptionId(subscriptionId);
			for (Invoice openInvoice : openInvoices) {
				invoiceRepository.save(openInvoice.markVoid());
			}
			return canceled;
		});
	}

	private SubscriptionDetails toDetails(Subscription subscription) {
		Catalog catalog = catalogRepository.findById(subscription.catalogId())
				.orElseThrow(() -> new ResourceNotFoundException("Catalogo da assinatura nao encontrado."));
		Plan plan = planRepository.findById(subscription.planId())
				.orElseThrow(() -> new ResourceNotFoundException("Plano da assinatura nao encontrado."));
		List<BoxItem> items = itemRepository.findAllByIds(subscription.itemIds());
		return new SubscriptionDetails(subscription, catalog, plan, items);
	}
}
