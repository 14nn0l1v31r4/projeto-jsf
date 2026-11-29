package br.com.boxclube.application;

import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutCommand;
import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutResult;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.application.service.CheckoutApplicationService;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.*;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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
class CheckoutApplicationServiceTest {

	@Mock
	private UserRepositoryPort userRepository;
	@Mock
	private CatalogRepositoryPort catalogRepository;
	@Mock
	private PlanRepositoryPort planRepository;
	@Mock
	private BoxItemRepositoryPort itemRepository;
	@Mock
	private CouponRepositoryPort couponRepository;
	@Mock
	private SubscriptionRepositoryPort subscriptionRepository;
	@Mock
	private InvoiceRepositoryPort invoiceRepository;
	@Mock
	private PaymentRepositoryPort paymentRepository;
	@Mock
	private PaymentGatewayPort gatewayPort;
	@Mock
	private IdempotencyPort idempotencyPort;

	private final Instant fixedNow = Instant.parse("2026-11-28T12:00:00Z");
	private final TransactionRunnerPort directTx = new TransactionRunnerPort() {
		@Override
		public <T> T executeInTransaction(Supplier<T> action) {
			return action.get();
		}
	};
	private CheckoutApplicationService service;

	private final UUID userId = UUID.randomUUID();
	private final UUID item1 = UUID.randomUUID();
	private final UUID item2 = UUID.randomUUID();
	private final User user = new User(userId, "Alice", "alice@example.com", "hash", "11032341882", fixedNow);
	private final Catalog coffee = new Catalog(UUID.randomUUID(), "COFFEE_ROAST", "Torra & Origem", "tag", "desc", true);
	private final Catalog studio = new Catalog(UUID.randomUUID(), "DESK_STUDIO", "Desk & Studio", "tag", "desc", true);
	private final Plan signature = new Plan(UUID.randomUUID(), "SIGNATURE", "Clube", "4 itens", 9990L, 101898L, 4, true);

	@BeforeEach
	void setUp() {
		service = new CheckoutApplicationService(
				userRepository, catalogRepository, planRepository, itemRepository, couponRepository,
				subscriptionRepository, invoiceRepository, paymentRepository,
				gatewayPort, idempotencyPort, directTx, Clock.fixed(fixedNow, ZoneOffset.UTC));
	}

	@Test
	void shouldReturnCachedIdempotentResultWithoutCallingGateway() {
		CheckoutResult cached = new CheckoutResult(
				UUID.randomUUID(), coffee.id(), coffee.code(), UUID.randomUUID(), UUID.randomUUID(),
				"tx-1", "SIMULATED_HTTP", PaymentMethod.PIX, PaymentStatus.PENDING,
				9990L, 0L, 9990L, "qr", "http://url", fixedNow.plusSeconds(1800));
		when(idempotencyPort.findCheckoutResult(userId, "idem-1")).thenReturn(Optional.of(cached));

		CheckoutResult result = service.checkout(new CheckoutCommand(
				userId, "idem-1", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX));

		assertThat(result).isEqualTo(cached);
		verifyNoInteractions(gatewayPort, subscriptionRepository);
	}

	@Test
	void shouldCreateSubscriptionInvoicePaymentWithCouponAndSaveIdempotency() {
		Coupon coupon = new Coupon(UUID.randomUUID(), "BEMVINDO10", 10, 100, 0, fixedNow.plusSeconds(3600), true);
		when(idempotencyPort.findCheckoutResult(userId, "idem-2")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-2")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-2")).thenReturn(Optional.empty());
		when(catalogRepository.findByCode("DESK_STUDIO")).thenReturn(Optional.of(studio));
		when(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(userId, studio.id())).thenReturn(false);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));
		when(planRepository.findByCode("SIGNATURE")).thenReturn(Optional.of(signature));
		when(itemRepository.findAllActiveByIds(List.of(item1, item2))).thenReturn(List.of(
				new BoxItem(item1, studio.id(), "S1", "I1", "C", "D", true),
				new BoxItem(item2, studio.id(), "S2", "I2", "C", "D", true)));
		when(couponRepository.findByCode("BEMVINDO10")).thenReturn(Optional.of(coupon));
		when(couponRepository.tryIncrementUsage(coupon.id(), fixedNow)).thenReturn(true);
		when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));
		when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));
		when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
		when(gatewayPort.createCharge(any())).thenReturn(new PaymentGatewayPort.GatewayChargeResponse(
				"SIMULATED_HTTP", "tx-999", "000201PIX", "http://pay/999", fixedNow.plusSeconds(1800)));

		CheckoutResult result = service.checkout(new CheckoutCommand(
				userId, "idem-2", "desk_studio", "signature", BillingCycle.MONTHLY, List.of(item1, item2), "bemvindo10", PaymentMethod.PIX));

		assertThat(result.catalogCode()).isEqualTo("DESK_STUDIO");
		assertThat(result.subtotalCents()).isEqualTo(9990L);
		assertThat(result.discountCents()).isEqualTo(999L);
		assertThat(result.totalCents()).isEqualTo(8991L);
		assertThat(result.externalTxId()).isEqualTo("tx-999");
		assertThat(result.status()).isEqualTo(PaymentStatus.PENDING);
		verify(couponRepository).tryIncrementUsage(coupon.id(), fixedNow);
		verify(idempotencyPort).saveCheckoutResult(eq(userId), eq("idem-2"), eq(result));
		verify(idempotencyPort).releaseLock(userId, "idem-2");
	}

	@Test
	void shouldRejectItemsFromDifferentCatalogDuplicateItemsLongKeyAndExhaustedCouponRace() {
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "k".repeat(101), "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(DomainValidationException.class);

		when(idempotencyPort.findCheckoutResult(userId, "idem-cross-cat")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-cross-cat")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-cross-cat")).thenReturn(Optional.empty());
		when(catalogRepository.findByCode("COFFEE_ROAST")).thenReturn(Optional.of(coffee));
		when(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(userId, coffee.id())).thenReturn(false);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));
		when(planRepository.findByCode("SIGNATURE")).thenReturn(Optional.of(signature));
		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of(
				new BoxItem(item1, studio.id(), "S1", "Item Studio", "C", "D", true)));
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-cross-cat", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("catalogo");

		when(idempotencyPort.findCheckoutResult(userId, "idem-dup-item")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-dup-item")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-dup-item")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-dup-item", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1, item1), null, PaymentMethod.PIX)))
				.isInstanceOf(DomainValidationException.class);

		Coupon coupon = new Coupon(UUID.randomUUID(), "CLUBE20", 20, 1, 0, fixedNow.plusSeconds(3600), true);
		when(idempotencyPort.findCheckoutResult(userId, "idem-race")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-race")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-race")).thenReturn(Optional.empty());
		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of(
				new BoxItem(item1, coffee.id(), "S1", "I1", "C", "D", true)));
		when(couponRepository.findByCode("CLUBE20")).thenReturn(Optional.of(coupon));
		when(gatewayPort.createCharge(any())).thenReturn(new PaymentGatewayPort.GatewayChargeResponse(
				"SIMULATED_HTTP", "tx-race", "qr", "url", fixedNow.plusSeconds(1800)));
		when(couponRepository.tryIncrementUsage(coupon.id(), fixedNow)).thenReturn(false);

		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-race", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), "CLUBE20", PaymentMethod.PIX)))
				.isInstanceOf(BusinessRuleException.class);
	}

	@Test
	void shouldHandleBusyLockDbFallbackDefaultCatalogNullCouponAndInvalidItemLists() {
		when(idempotencyPort.findCheckoutResult(userId, "idem-busy")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-busy")).thenReturn(false);
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-busy", null, "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(BusinessRuleException.class);

		Subscription existingSub = Subscription.createPending(userId, coffee, signature, BillingCycle.MONTHLY, List.of(item1), fixedNow);
		Invoice existingInv = Invoice.createOpen(existingSub.id(), null, 9990L, 0L, 9990L, fixedNow.plusSeconds(1800), fixedNow);
		Payment existingPay = Payment.createPending(existingInv.id(), "idem-db", "SIM", "tx-db", PaymentMethod.PIX, 9990L, "qr", "url", fixedNow.plusSeconds(1800), fixedNow);
		when(idempotencyPort.findCheckoutResult(userId, "idem-db")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-db")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-db")).thenReturn(Optional.of(existingPay));
		when(invoiceRepository.findById(existingInv.id())).thenReturn(Optional.of(existingInv));
		when(subscriptionRepository.findById(existingSub.id())).thenReturn(Optional.of(existingSub));
		when(catalogRepository.findById(coffee.id())).thenReturn(Optional.of(coffee));

		CheckoutResult replayed = service.checkout(new CheckoutCommand(
				userId, "idem-db", null, "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX));
		assertThat(replayed.paymentId()).isEqualTo(existingPay.id());
		assertThat(replayed.catalogCode()).isEqualTo("COFFEE_ROAST");
		verify(idempotencyPort).saveCheckoutResult(userId, "idem-db", replayed);
		verify(gatewayPort, never()).createCharge(any());

		String exact100 = "k".repeat(100);
		when(idempotencyPort.findCheckoutResult(userId, exact100)).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, exact100)).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, exact100)).thenReturn(Optional.empty());
		when(catalogRepository.findByCode("COFFEE_ROAST")).thenReturn(Optional.of(coffee));
		when(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(userId, coffee.id())).thenReturn(false);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));
		when(planRepository.findByCode("SIGNATURE")).thenReturn(Optional.of(signature));
		when(itemRepository.findAllActiveByIds(List.of(item1))).thenReturn(List.of(new BoxItem(item1, coffee.id(), "S1", "I1", "C", "D", true)));
		when(gatewayPort.createCharge(any())).thenReturn(new PaymentGatewayPort.GatewayChargeResponse(
				"SIM", "tx-nocoupon", "qr", "url", fixedNow.plusSeconds(1800)));
		when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		when(invoiceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		CheckoutResult noCouponResult = service.checkout(new CheckoutCommand(
				userId, exact100, null, "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX));
		assertThat(noCouponResult.discountCents()).isZero();
		assertThat(noCouponResult.catalogCode()).isEqualTo("COFFEE_ROAST");

		when(idempotencyPort.findCheckoutResult(userId, "idem-bad-items")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-bad-items")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-bad-items")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-bad-items", null, "SIGNATURE", BillingCycle.MONTHLY, List.of(), null, PaymentMethod.PIX)))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-bad-items", null, "SIGNATURE", BillingCycle.MONTHLY, Arrays.asList(item1, null), null, PaymentMethod.PIX)))
				.isInstanceOf(DomainValidationException.class);
	}

	@Test
	void shouldRejectBlankIdempotencyKeyActiveSameCatalogMissingItemsOrUnknownCatalogOrPlan() {
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "  ", null, "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(DomainValidationException.class);

		when(idempotencyPort.findCheckoutResult(userId, "idem-3")).thenReturn(Optional.empty());
		when(idempotencyPort.tryAcquireLock(userId, "idem-3")).thenReturn(true);
		when(paymentRepository.findByUserIdAndIdempotencyKey(userId, "idem-3")).thenReturn(Optional.empty());
		when(catalogRepository.findByCode("UNKNOWN_CAT")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-3", "UNKNOWN_CAT", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(ResourceNotFoundException.class);

		when(catalogRepository.findByCode("COFFEE_ROAST")).thenReturn(Optional.of(coffee));
		when(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(userId, coffee.id())).thenReturn(true);
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-3", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(BusinessRuleException.class);

		when(subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(userId, coffee.id())).thenReturn(false);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));
		when(planRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-3", "COFFEE_ROAST", "UNKNOWN", BillingCycle.MONTHLY, List.of(item1), null, PaymentMethod.PIX)))
				.isInstanceOf(ResourceNotFoundException.class);

		when(planRepository.findByCode("SIGNATURE")).thenReturn(Optional.of(signature));
		when(itemRepository.findAllActiveByIds(List.of(item1, item2))).thenReturn(List.of(
				new BoxItem(item1, coffee.id(), "S1", "I1", "C", "D", true)));
		assertThatThrownBy(() -> service.checkout(new CheckoutCommand(
				userId, "idem-3", "COFFEE_ROAST", "SIGNATURE", BillingCycle.MONTHLY, List.of(item1, item2), null, PaymentMethod.PIX)))
				.isInstanceOf(ResourceNotFoundException.class);
	}
}
