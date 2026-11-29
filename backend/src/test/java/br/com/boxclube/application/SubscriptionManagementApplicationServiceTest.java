package br.com.boxclube.application;

import br.com.boxclube.application.port.in.ChangeSubscriptionPlanUseCase.ChangePlanCommand;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.application.service.SubscriptionManagementApplicationService;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.ForbiddenAccessException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.*;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.InvoiceStatus;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionManagementApplicationServiceTest {

	@Mock
	private SubscriptionRepositoryPort subscriptionRepository;
	@Mock
	private CatalogRepositoryPort catalogRepository;
	@Mock
	private PlanRepositoryPort planRepository;
	@Mock
	private BoxItemRepositoryPort itemRepository;
	@Mock
	private InvoiceRepositoryPort invoiceRepository;

	private final Instant fixedNow = Instant.parse("2026-11-28T12:00:00Z");
	private final TransactionRunnerPort directTx = new TransactionRunnerPort() {
		@Override
		public <T> T executeInTransaction(Supplier<T> action) {
			return action.get();
		}
	};
	private SubscriptionManagementApplicationService service;

	private final UUID userId = UUID.randomUUID();
	private final UUID otherUserId = UUID.randomUUID();
	private final UUID item1 = UUID.randomUUID();
	private final Catalog coffee = new Catalog(UUID.randomUUID(), "COFFEE_ROAST", "Torra & Origem", "tag", "desc", true);
	private final Catalog studio = new Catalog(UUID.randomUUID(), "DESK_STUDIO", "Desk & Studio", "tag", "desc", true);
	private final Plan essential = new Plan(UUID.randomUUID(), "ESSENTIAL", "Essencial", "2", 5990L, 61098L, 2, true);
	private final Plan signature = new Plan(UUID.randomUUID(), "SIGNATURE", "Clube", "4", 9990L, 101898L, 4, true);

	@BeforeEach
	void setUp() {
		service = new SubscriptionManagementApplicationService(
				subscriptionRepository, catalogRepository, planRepository, itemRepository, invoiceRepository,
				directTx, Clock.fixed(fixedNow, ZoneOffset.UTC));
	}

	@Test
	void shouldReturnSubscriptionDetailsAndListAllUserSubscriptionsIncludingDeactivatedItems() {
		Subscription sub = Subscription.createPending(userId, coffee, signature, BillingCycle.MONTHLY, List.of(item1), fixedNow).activate(fixedNow);
		BoxItem deactivatedItem = new BoxItem(item1, coffee.id(), "S1", "Cafe Antigo", "CAFE", "D", false);
		when(subscriptionRepository.findLatestByUserId(userId)).thenReturn(Optional.of(sub));
		when(subscriptionRepository.findAllByUserId(userId)).thenReturn(List.of(sub));
		when(catalogRepository.findById(coffee.id())).thenReturn(Optional.of(coffee));
		when(planRepository.findById(signature.id())).thenReturn(Optional.of(signature));
		when(itemRepository.findAllByIds(List.of(item1))).thenReturn(List.of(deactivatedItem));

		var details = service.getMySubscription(userId);
		assertThat(details.subscription()).isEqualTo(sub);
		assertThat(details.catalog()).isEqualTo(coffee);
		assertThat(details.plan()).isEqualTo(signature);
		assertThat(details.items()).containsExactly(deactivatedItem);

		assertThat(service.listMySubscriptions(userId)).containsExactly(details);
	}

	@Test
	void shouldChangePlanRecalculatePeriodRejectWrongCatalogDuplicatesMissingItemsAndIdor() {
		Subscription active = Subscription.createPending(userId, coffee, signature, BillingCycle.MONTHLY, List.of(item1), fixedNow).activate(fixedNow);
		BoxItem coffeeItem = new BoxItem(item1, coffee.id(), "S1", "Cafe", "CAFE", "D", true);
		BoxItem studioItem = new BoxItem(item1, studio.id(), "D1", "Caderno", "PAPELARIA", "D", true);
		when(subscriptionRepository.findById(active.id())).thenReturn(Optional.of(active));

		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				otherUserId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, List.of(item1))))
				.isInstanceOf(ForbiddenAccessException.class);

		when(planRepository.findByCode("ESSENTIAL")).thenReturn(Optional.of(essential));
		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				userId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, List.of())))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				userId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, Arrays.asList(item1, null))))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				userId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, List.of(item1, item1))))
				.isInstanceOf(DomainValidationException.class);

		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of());
		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				userId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, List.of(item1))))
				.isInstanceOf(ResourceNotFoundException.class);

		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of(studioItem));
		assertThatThrownBy(() -> service.changePlan(new ChangePlanCommand(
				userId, active.id(), "ESSENTIAL", BillingCycle.MONTHLY, List.of(item1))))
				.isInstanceOf(BusinessRuleException.class);

		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of(coffeeItem));
		when(catalogRepository.findById(coffee.id())).thenReturn(Optional.of(coffee));
		when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

		var changed = service.changePlan(new ChangePlanCommand(
				userId, active.id(), "essential", BillingCycle.ANNUAL, List.of(item1)));
		assertThat(changed.plan().code()).isEqualTo("ESSENTIAL");
		assertThat(changed.catalog().code()).isEqualTo("COFFEE_ROAST");
		assertThat(changed.subscription().billingCycle()).isEqualTo(BillingCycle.ANNUAL);
		assertThat(changed.subscription().currentPeriodEnd()).isEqualTo(fixedNow.plus(365, ChronoUnit.DAYS));
	}

	@Test
	void shouldCancelSubscriptionAndVoidOpenInvoicesAndRejectIdor() {
		Subscription pending = Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY, List.of(item1), fixedNow);
		Invoice openInvoice = Invoice.createOpen(pending.id(), null, 5990L, 0L, 5990L, fixedNow.plusSeconds(1800), fixedNow);
		when(subscriptionRepository.findById(pending.id())).thenReturn(Optional.of(pending));

		assertThatThrownBy(() -> service.cancel(otherUserId, pending.id()))
				.isInstanceOf(ForbiddenAccessException.class);

		when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));
		when(invoiceRepository.findOpenBySubscriptionId(pending.id())).thenReturn(List.of(openInvoice));
		when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

		Subscription canceled = service.cancel(userId, pending.id());
		assertThat(canceled.status()).isEqualTo(SubscriptionStatus.CANCELED);
		assertThat(canceled.canceledAt()).isEqualTo(fixedNow);
		verify(invoiceRepository).save(argThat(inv -> inv.status() == InvoiceStatus.VOID));
	}

	@Test
	void shouldThrowNotFoundWhenSubscriptionMissing() {
		when(subscriptionRepository.findLatestByUserId(userId)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.getMySubscription(userId)).isInstanceOf(ResourceNotFoundException.class);
	}
}
