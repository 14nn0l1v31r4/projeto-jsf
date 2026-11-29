package br.com.boxclube.application;

import br.com.boxclube.application.port.in.EnqueuePaymentWebhookUseCase.WebhookIngressCommand;
import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase.WebhookProcessCommand;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.application.service.WebhookApplicationService;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.UnauthorizedAccessException;
import br.com.boxclube.domain.model.*;
import br.com.boxclube.domain.model.enums.*;
import br.com.boxclube.domain.service.HmacSignatureVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookApplicationServiceTest {

	@Mock
	private WebhookQueuePort queuePort;
	@Mock
	private WebhookEventRepositoryPort webhookEventRepository;
	@Mock
	private PaymentRepositoryPort paymentRepository;
	@Mock
	private InvoiceRepositoryPort invoiceRepository;
	@Mock
	private SubscriptionRepositoryPort subscriptionRepository;
	@Mock
	private CatalogAndStatusCachePort cachePort;

	private static final String SECRET = "test-webhook-hmac-secret-key-32bytes!";
	private final Instant fixedNow = Instant.parse("2026-11-28T12:00:00Z");
	private final TransactionRunnerPort directTx = new TransactionRunnerPort() {
		@Override
		public <T> T executeInTransaction(Supplier<T> action) {
			return action.get();
		}
	};
	private WebhookApplicationService service;

	@BeforeEach
	void setUp() {
		service = new WebhookApplicationService(
				SECRET, queuePort, webhookEventRepository, paymentRepository,
				invoiceRepository, subscriptionRepository, cachePort,
				directTx, Clock.fixed(fixedNow, ZoneOffset.UTC));
	}

	@Test
	void shouldValidateHmacOnEnqueueAndPublishValidMessage() {
		String raw = "{\"externalEventId\":\"evt-1\",\"externalTxId\":\"tx-1\",\"eventType\":\"PAYMENT_PAID\"}";
		String validSig = HmacSignatureVerifier.sign(raw, SECRET);

		assertThatThrownBy(() -> service.enqueue(new WebhookIngressCommand(
				raw, "invalid", "evt-1", "SIMULATED_HTTP", "tx-1", "PAYMENT_PAID")))
				.isInstanceOf(UnauthorizedAccessException.class);
		verifyNoInteractions(queuePort);

		service.enqueue(new WebhookIngressCommand(raw, validSig, "evt-1", "SIMULATED_HTTP", "tx-1", "PAYMENT_PAID"));
		verify(queuePort).publish(new WebhookProcessCommand("evt-1", "SIMULATED_HTTP", "tx-1", "PAYMENT_PAID", raw));
	}

	@Test
	void shouldDeduplicateAlreadyProcessedEvent() {
		when(webhookEventRepository.existsByExternalEventId("evt-dup")).thenReturn(true);

		service.process(new WebhookProcessCommand("evt-dup", "SIM", "tx-1", "PAYMENT_PAID", "{}"));

		verifyNoInteractions(paymentRepository, invoiceRepository, subscriptionRepository, cachePort);
	}

	@Test
	void shouldActivateSubscriptionAndEvictCacheOnPaymentPaid() {
		Catalog coffee = new Catalog(UUID.randomUUID(), "COFFEE_ROAST", "Torra", "t", "d", true);
		Plan plan = new Plan(UUID.randomUUID(), "ESSENTIAL", "E", "d", 5990L, 61098L, 2, true);
		Subscription sub = Subscription.createPending(UUID.randomUUID(), coffee, plan, BillingCycle.MONTHLY, List.of(UUID.randomUUID()), fixedNow);
		Invoice invoice = Invoice.createOpen(sub.id(), null, 5990L, 0L, 5990L, fixedNow.plusSeconds(1800), fixedNow);
		Payment payment = Payment.createPending(invoice.id(), "k1", "SIM", "tx-paid", PaymentMethod.PIX, 5990L, "qr", "url", fixedNow.plusSeconds(1800), fixedNow);

		when(webhookEventRepository.existsByExternalEventId("evt-paid")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-paid")).thenReturn(Optional.of(payment));
		when(invoiceRepository.findById(invoice.id())).thenReturn(Optional.of(invoice));
		when(subscriptionRepository.findById(sub.id())).thenReturn(Optional.of(sub));

		service.process(new WebhookProcessCommand("evt-paid", "SIM", "tx-paid", "PAYMENT_PAID", "{}"));

		verify(paymentRepository).save(argThat(p -> p.status() == PaymentStatus.PAID));
		verify(invoiceRepository).save(argThat(i -> i.status() == InvoiceStatus.PAID));
		verify(subscriptionRepository).save(argThat(s -> s.status() == SubscriptionStatus.ACTIVE));
		verify(webhookEventRepository).save(argThat(e -> e.status() == WebhookProcessingStatus.PROCESSED));
		verify(cachePort).evictPaymentStatus(payment.id());
	}

	@Test
	void shouldMarkFailedOrExpiredWithoutActivatingSubscriptionAndRejectUnknownEvent() {
		Payment payment = Payment.createPending(UUID.randomUUID(), "k2", "SIM", "tx-fail", PaymentMethod.PIX, 5990L, "qr", "url", fixedNow.plusSeconds(1800), fixedNow);
		when(webhookEventRepository.existsByExternalEventId("evt-fail")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-fail")).thenReturn(Optional.of(payment));

		service.process(new WebhookProcessCommand("evt-fail", "SIM", "tx-fail", "PAYMENT_FAILED", "{}"));

		verify(paymentRepository).save(argThat(p -> p.status() == PaymentStatus.FAILED));
		verifyNoInteractions(invoiceRepository, subscriptionRepository);
		verify(cachePort).evictPaymentStatus(payment.id());

		when(webhookEventRepository.existsByExternalEventId("evt-bad")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-fail")).thenReturn(Optional.of(payment));
		assertThatThrownBy(() -> service.process(new WebhookProcessCommand("evt-bad", "SIM", "tx-fail", "UNKNOWN_EVENT", "{}")))
				.isInstanceOf(DomainValidationException.class);
	}

	@Test
	void shouldHandleLatePaidWebhookForVoidedInvoiceAndRepeatFinalStateAndExpired() {
		Catalog coffee = new Catalog(UUID.randomUUID(), "COFFEE_ROAST", "Torra", "t", "d", true);
		Plan plan = new Plan(UUID.randomUUID(), "ESSENTIAL", "E", "d", 5990L, 61098L, 2, true);
		Subscription canceledSub = Subscription.createPending(UUID.randomUUID(), coffee, plan, BillingCycle.MONTHLY, List.of(UUID.randomUUID()), fixedNow).cancel(fixedNow);
		Invoice voidInvoice = Invoice.createOpen(canceledSub.id(), null, 5990L, 0L, 5990L, fixedNow.plusSeconds(1800), fixedNow).markVoid();
		Payment pendingForCanceled = Payment.createPending(voidInvoice.id(), "k-late", "SIM", "tx-late", PaymentMethod.PIX, 5990L, "qr", "url", fixedNow.plusSeconds(1800), fixedNow);

		when(webhookEventRepository.existsByExternalEventId("evt-late")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-late")).thenReturn(Optional.of(pendingForCanceled));
		when(invoiceRepository.findById(voidInvoice.id())).thenReturn(Optional.of(voidInvoice));

		service.process(new WebhookProcessCommand("evt-late", "SIM", "tx-late", "PAYMENT_PAID", "{}"));

		verify(paymentRepository).save(argThat(p -> p.status() == PaymentStatus.PAID));
		verify(invoiceRepository, never()).save(any());
		verify(subscriptionRepository, never()).save(any());
		verify(webhookEventRepository).save(argThat(e -> e.status() == WebhookProcessingStatus.IGNORED && e.errorMessage() != null));
		verify(cachePort).evictPaymentStatus(pendingForCanceled.id());

		Payment alreadyPaid = pendingForCanceled.applyStatusTransition(PaymentStatus.PAID, fixedNow).payment();
		when(webhookEventRepository.existsByExternalEventId("evt-repeat")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-already-paid")).thenReturn(Optional.of(alreadyPaid));
		service.process(new WebhookProcessCommand("evt-repeat", "SIM", "tx-already-paid", "PAYMENT_PAID", "{}"));
		verify(webhookEventRepository).save(argThat(e -> e.externalEventId().equals("evt-repeat") && e.status() == WebhookProcessingStatus.IGNORED));

		Payment expPayment = Payment.createPending(UUID.randomUUID(), "k-exp", "SIM", "tx-exp", PaymentMethod.PIX, 5990L, "qr", "url", fixedNow.plusSeconds(60), fixedNow);
		when(webhookEventRepository.existsByExternalEventId("evt-exp")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-exp")).thenReturn(Optional.of(expPayment));
		service.process(new WebhookProcessCommand("evt-exp", "SIM", "tx-exp", "PAYMENT_EXPIRED", "{}"));
		verify(paymentRepository).save(argThat(p -> p.id().equals(expPayment.id()) && p.status() == PaymentStatus.EXPIRED));

		// Open invoice but subscription already canceled -> ignored without activating
		Invoice openInvForCanceled = Invoice.createOpen(canceledSub.id(), null, 5990L, 0L, 5990L, fixedNow.plusSeconds(1800), fixedNow);
		Payment payForCanceledSub = Payment.createPending(openInvForCanceled.id(), "k-csub", "SIM", "tx-csub", PaymentMethod.PIX, 5990L, "qr", "url", fixedNow.plusSeconds(1800), fixedNow);
		when(webhookEventRepository.existsByExternalEventId("evt-csub")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-csub")).thenReturn(Optional.of(payForCanceledSub));
		when(invoiceRepository.findById(openInvForCanceled.id())).thenReturn(Optional.of(openInvForCanceled));
		when(subscriptionRepository.findById(canceledSub.id())).thenReturn(Optional.of(canceledSub));
		service.process(new WebhookProcessCommand("evt-csub", "SIM", "tx-csub", "PAYMENT_PAID", "{}"));
		verify(webhookEventRepository).save(argThat(e -> e.externalEventId().equals("evt-csub") && e.status() == WebhookProcessingStatus.IGNORED));
		verify(cachePort).evictPaymentStatus(payForCanceledSub.id());

		// Unknown externalTxId throws ResourceNotFoundException
		when(webhookEventRepository.existsByExternalEventId("evt-missing")).thenReturn(false);
		when(paymentRepository.findByExternalTxId("tx-missing")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.process(new WebhookProcessCommand("evt-missing", "SIM", "tx-missing", "PAYMENT_PAID", "{}")))
				.isInstanceOf(br.com.boxclube.domain.exception.ResourceNotFoundException.class);
	}
}
