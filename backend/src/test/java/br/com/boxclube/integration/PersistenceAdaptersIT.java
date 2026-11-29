package br.com.boxclube.integration;

import br.com.boxclube.TestcontainersConfiguration;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.domain.model.*;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.WebhookProcessingStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PersistenceAdaptersIT {

	@Autowired
	private CatalogRepositoryPort catalogRepository;
	@Autowired
	private PlanRepositoryPort planRepository;
	@Autowired
	private BoxItemRepositoryPort itemRepository;
	@Autowired
	private CouponRepositoryPort couponRepository;
	@Autowired
	private UserRepositoryPort userRepository;
	@Autowired
	private SubscriptionRepositoryPort subscriptionRepository;
	@Autowired
	private InvoiceRepositoryPort invoiceRepository;
	@Autowired
	private PaymentRepositoryPort paymentRepository;
	@Autowired
	private WebhookEventRepositoryPort webhookEventRepository;

	@Test
	void shouldLoadFlywaySeededCatalogAndPersistFullAggregateWithUniqueConstraints() {
		List<Catalog> catalogs = catalogRepository.findAllActive();
		List<Plan> plans = planRepository.findAllActive();
		List<BoxItem> allItems = itemRepository.findAllActive();
		assertThat(catalogs).hasSize(3);
		assertThat(plans).hasSize(3);
		assertThat(allItems).hasSize(20);
		assertThat(couponRepository.findByCode("BEMVINDO10")).isPresent();

		Catalog coffee = catalogRepository.findByCode("COFFEE_ROAST").orElseThrow();
		Catalog studio = catalogRepository.findByCode("DESK_STUDIO").orElseThrow();
		List<BoxItem> coffeeItems = itemRepository.findAllActiveByCatalogId(coffee.id());
		List<BoxItem> studioItems = itemRepository.findAllActiveByCatalogId(studio.id());
		assertThat(coffeeItems).hasSize(8);
		assertThat(studioItems).hasSize(6);

		Instant now = Instant.now();
		User user = userRepository.save(new User(
				UUID.randomUUID(), "Maria", "maria-" + UUID.randomUUID() + "@test.com",
				"$2a$10$hash", "11032341882", now));
		Plan essential = planRepository.findByCode("ESSENTIAL").orElseThrow();

		Subscription sub = subscriptionRepository.save(Subscription.createPending(
				user.id(), coffee, essential, BillingCycle.MONTHLY,
				List.of(coffeeItems.get(0).id(), coffeeItems.get(1).id()), now));
		Subscription studioSub = subscriptionRepository.save(Subscription.createPending(
				user.id(), studio, essential, BillingCycle.MONTHLY,
				List.of(studioItems.get(0).id()), now.plusSeconds(1)));
		assertThat(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(user.id(), coffee.id())).isTrue();
		assertThat(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(user.id(), studio.id())).isTrue();
		assertThat(subscriptionRepository.findAllByUserId(user.id())).hasSize(2);
		assertThat(subscriptionRepository.findById(sub.id()))
				.isPresent()
				.get()
				.extracting(Subscription::itemIds)
				.asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.list(UUID.class))
				.containsExactlyInAnyOrder(coffeeItems.get(0).id(), coffeeItems.get(1).id());
		assertThat(studioSub.catalogId()).isEqualTo(studio.id());

		Invoice invoice = invoiceRepository.save(Invoice.createOpen(
				sub.id(), null, 5990L, 0L, 5990L, now.plusSeconds(1800), now));
		assertThat(invoiceRepository.findOpenBySubscriptionId(sub.id())).hasSize(1);

		String idemKey = "idem-" + UUID.randomUUID();
		String txId = "tx-" + UUID.randomUUID();
		Payment payment = paymentRepository.save(Payment.createPending(
				invoice.id(), idemKey, "SIMULATED_HTTP", txId,
				PaymentMethod.PIX, 5990L, "qr", "http://pay", now.plusSeconds(1800), now));

		assertThat(paymentRepository.findOwnerUserIdByPaymentId(payment.id())).contains(user.id());
		assertThat(paymentRepository.findAllByUserId(user.id())).extracting(Payment::id).contains(payment.id());

		Payment duplicateKeyPayment = Payment.createPending(
				invoice.id(), idemKey, "SIMULATED_HTTP", "tx-" + UUID.randomUUID(),
				PaymentMethod.PIX, 5990L, "qr", "http://pay", now.plusSeconds(1800), now);
		assertThatThrownBy(() -> paymentRepository.save(duplicateKeyPayment))
				.isInstanceOf(DataIntegrityViolationException.class);

		String evtId = "evt-" + UUID.randomUUID();
		webhookEventRepository.save(new WebhookEvent(
				UUID.randomUUID(), evtId, "SIMULATED_HTTP", "PAYMENT_PAID",
				"{}", WebhookProcessingStatus.PROCESSED, 1, now, null, now));
		assertThat(webhookEventRepository.existsByExternalEventId(evtId)).isTrue();
	}
}
