package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Invoice;
import br.com.boxclube.domain.model.Plan;
import br.com.boxclube.domain.model.Subscription;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.InvoiceStatus;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubscriptionTest {

	private final Instant now = Instant.parse("2026-11-28T12:00:00Z");
	private final UUID userId = UUID.randomUUID();
	private final Catalog coffee = new Catalog(UUID.randomUUID(), "COFFEE_ROAST", "Torra & Origem", "tag", "desc", true);
	private final Plan essential = new Plan(UUID.randomUUID(), "ESSENTIAL", "Essencial", "2 itens", 5990L, 61098L, 2, true);
	private final Plan signature = new Plan(UUID.randomUUID(), "SIGNATURE", "Clube", "4 itens", 9990L, 101898L, 4, true);

	@Test
	void shouldCreatePendingAndActivateMonthlyAndAnnualSubscriptions() {
		List<UUID> items = List.of(UUID.randomUUID(), UUID.randomUUID());
		Subscription monthly = Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY, items, now);
		assertThat(monthly.status()).isEqualTo(SubscriptionStatus.PENDING_PAYMENT);
		assertThat(monthly.itemIds()).containsExactlyElementsOf(items);
		assertThat(monthly.userId()).isEqualTo(userId);
		assertThat(monthly.catalogId()).isEqualTo(coffee.id());
		assertThat(monthly.planId()).isEqualTo(essential.id());

		Subscription activeMonthly = monthly.activate(now.plusSeconds(60));
		assertThat(activeMonthly.status()).isEqualTo(SubscriptionStatus.ACTIVE);
		assertThat(activeMonthly.currentPeriodStart()).isEqualTo(now.plusSeconds(60));
		assertThat(activeMonthly.currentPeriodEnd()).isEqualTo(now.plusSeconds(60).plus(30, ChronoUnit.DAYS));

		Subscription annual = Subscription.createPending(userId, coffee, signature, BillingCycle.ANNUAL, items, now);
		Subscription activeAnnual = annual.activate(now);
		assertThat(activeAnnual.currentPeriodEnd()).isEqualTo(now.plus(365, ChronoUnit.DAYS));
	}

	@Test
	void shouldRejectInactiveCatalogEmptyDuplicateOrOverQuotaItemsAndInactivePlan() {
		UUID item1 = UUID.randomUUID();
		Catalog inactiveCatalog = new Catalog(UUID.randomUUID(), "OFF_CAT", "Off", "t", "d", false);
		Plan inactive = new Plan(UUID.randomUUID(), "OFF", "Off", "x", 1000L, 10000L, 2, false);

		assertThatThrownBy(() -> Subscription.createPending(userId, inactiveCatalog, essential, BillingCycle.MONTHLY, List.of(item1), now))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> Subscription.createPending(userId, null, essential, BillingCycle.MONTHLY, List.of(item1), now))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> Subscription.createPending(userId, coffee, inactive, BillingCycle.MONTHLY, List.of(item1), now))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY, List.of(), now))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY, List.of(item1, item1), now))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY,
				List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), now))
				.isInstanceOf(BusinessRuleException.class);
	}

	@Test
	void shouldChangePlanOnlyWhenActiveAndRespectNewQuota() {
		List<UUID> fourItems = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
		Subscription pending = Subscription.createPending(userId, coffee, signature, BillingCycle.MONTHLY, fourItems, now);

		assertThatThrownBy(() -> pending.changePlan(essential, BillingCycle.MONTHLY, List.of(fourItems.get(0))))
				.isInstanceOf(BusinessRuleException.class);

		Subscription active = pending.activate(now);
		assertThatThrownBy(() -> active.changePlan(essential, BillingCycle.MONTHLY, fourItems))
				.isInstanceOf(BusinessRuleException.class);

		List<UUID> twoItems = List.of(fourItems.get(0), fourItems.get(1));
		Subscription changed = active.changePlan(essential, BillingCycle.ANNUAL, twoItems);
		assertThat(changed.planId()).isEqualTo(essential.id());
		assertThat(changed.catalogId()).isEqualTo(coffee.id());
		assertThat(changed.billingCycle()).isEqualTo(BillingCycle.ANNUAL);
		assertThat(changed.itemIds()).containsExactlyElementsOf(twoItems);
		assertThat(changed.status()).isEqualTo(SubscriptionStatus.ACTIVE);
	}

	@Test
	void shouldCancelActiveOrPendingAndRejectDoubleCancelOrActivatingActive() {
		Subscription pending = Subscription.createPending(userId, coffee, essential, BillingCycle.MONTHLY, List.of(UUID.randomUUID()), now);
		Subscription canceledFromPending = pending.cancel(now.plusSeconds(10));
		assertThat(canceledFromPending.status()).isEqualTo(SubscriptionStatus.CANCELED);
		assertThat(canceledFromPending.canceledAt()).isEqualTo(now.plusSeconds(10));

		assertThatThrownBy(() -> canceledFromPending.cancel(now.plusSeconds(20)))
				.isInstanceOf(BusinessRuleException.class);

		Subscription active = pending.activate(now);
		assertThatThrownBy(() -> active.activate(now.plusSeconds(5)))
				.isInstanceOf(BusinessRuleException.class);

		Subscription canceledFromActive = active.cancel(now.plusSeconds(30));
		assertThat(canceledFromActive.status()).isEqualTo(SubscriptionStatus.CANCELED);
		assertThat(canceledFromActive.canceledAt()).isEqualTo(now.plusSeconds(30));
	}

	@Test
	void shouldTransitionInvoiceStatusCorrectly() {
		Invoice open = Invoice.createOpen(UUID.randomUUID(), null, 5990L, 0L, 5990L, now.plusSeconds(1800), now);
		assertThat(open.status()).isEqualTo(InvoiceStatus.OPEN);

		Invoice paid = open.markPaid(now.plusSeconds(60));
		assertThat(paid.status()).isEqualTo(InvoiceStatus.PAID);
		assertThat(paid.paidAt()).isEqualTo(now.plusSeconds(60));
		assertThatThrownBy(() -> paid.markPaid(now.plusSeconds(90))).isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(paid::markVoid).isInstanceOf(BusinessRuleException.class);

		Invoice voided = open.markVoid();
		assertThat(voided.status()).isEqualTo(InvoiceStatus.VOID);
		assertThatThrownBy(voided::markVoid).isInstanceOf(BusinessRuleException.class);
	}
}
