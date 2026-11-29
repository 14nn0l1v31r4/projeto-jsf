package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.EnqueuePaymentWebhookUseCase;
import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.exception.UnauthorizedAccessException;
import br.com.boxclube.domain.model.Invoice;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.Subscription;
import br.com.boxclube.domain.model.WebhookEvent;
import br.com.boxclube.domain.model.enums.InvoiceStatus;
import br.com.boxclube.domain.model.enums.PaymentStatus;
import br.com.boxclube.domain.model.enums.SubscriptionStatus;
import br.com.boxclube.domain.model.enums.WebhookProcessingStatus;
import br.com.boxclube.domain.service.HmacSignatureVerifier;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public class WebhookApplicationService implements EnqueuePaymentWebhookUseCase, ProcessPaymentWebhookUseCase {

	private final String webhookSecret;
	private final WebhookQueuePort queuePort;
	private final WebhookEventRepositoryPort webhookEventRepository;
	private final PaymentRepositoryPort paymentRepository;
	private final InvoiceRepositoryPort invoiceRepository;
	private final SubscriptionRepositoryPort subscriptionRepository;
	private final CatalogAndStatusCachePort cachePort;
	private final TransactionRunnerPort transactionRunner;
	private final Clock clock;

	public WebhookApplicationService(
			String webhookSecret,
			WebhookQueuePort queuePort,
			WebhookEventRepositoryPort webhookEventRepository,
			PaymentRepositoryPort paymentRepository,
			InvoiceRepositoryPort invoiceRepository,
			SubscriptionRepositoryPort subscriptionRepository,
			CatalogAndStatusCachePort cachePort,
			TransactionRunnerPort transactionRunner,
			Clock clock
	) {
		this.webhookSecret = webhookSecret;
		this.queuePort = queuePort;
		this.webhookEventRepository = webhookEventRepository;
		this.paymentRepository = paymentRepository;
		this.invoiceRepository = invoiceRepository;
		this.subscriptionRepository = subscriptionRepository;
		this.cachePort = cachePort;
		this.transactionRunner = transactionRunner;
		this.clock = clock;
	}

	@Override
	public void verifySignature(String rawPayload, String signatureHeader) {
		if (!HmacSignatureVerifier.verify(rawPayload, signatureHeader, webhookSecret)) {
			throw new UnauthorizedAccessException("Assinatura HMAC do webhook invalida.");
		}
	}

	@Override
	public void enqueue(WebhookIngressCommand command) {
		if (command == null) {
			throw new UnauthorizedAccessException("Assinatura HMAC do webhook invalida.");
		}
		verifySignature(command.rawPayload(), command.signatureHeader());
		queuePort.publish(new WebhookProcessCommand(
				command.externalEventId(),
				command.provider(),
				command.externalTxId(),
				command.eventType(),
				command.rawPayload()
		));
	}

	@Override
	public void process(WebhookProcessCommand command) {
		Instant now = clock.instant();
		UUID paymentIdToEvict = transactionRunner.executeInTransaction(() -> {
			if (webhookEventRepository.existsByExternalEventId(command.externalEventId())) {
				return null;
			}
			Payment payment = paymentRepository.findByExternalTxId(command.externalTxId())
					.orElseThrow(() -> new ResourceNotFoundException("Pagamento nao encontrado para tx: " + command.externalTxId()));

			PaymentStatus targetStatus = mapEventType(command.eventType());
			Payment.TransitionResult transition = payment.applyStatusTransition(targetStatus, now);

			if (!transition.changed()) {
				webhookEventRepository.save(new WebhookEvent(
						UUID.randomUUID(), command.externalEventId(), command.provider(), command.eventType(),
						command.rawPayload(), WebhookProcessingStatus.IGNORED, 1, now, null, now));
				return null;
			}

			paymentRepository.save(transition.payment());
			if (targetStatus == PaymentStatus.PAID) {
				Invoice invoice = invoiceRepository.findById(payment.invoiceId())
						.orElseThrow(() -> new ResourceNotFoundException("Fatura nao encontrada."));
				if (invoice.status() != InvoiceStatus.OPEN) {
					webhookEventRepository.save(new WebhookEvent(
							UUID.randomUUID(), command.externalEventId(), command.provider(), command.eventType(),
							command.rawPayload(), WebhookProcessingStatus.IGNORED, 1, now,
							"Pagamento confirmado apos anulacao da fatura; requer estorno manual.", now));
					return payment.id();
				}

				Subscription subscription = subscriptionRepository.findById(invoice.subscriptionId())
						.orElseThrow(() -> new ResourceNotFoundException("Assinatura nao encontrada."));
				if (subscription.status() != SubscriptionStatus.PENDING_PAYMENT) {
					webhookEventRepository.save(new WebhookEvent(
							UUID.randomUUID(), command.externalEventId(), command.provider(), command.eventType(),
							command.rawPayload(), WebhookProcessingStatus.IGNORED, 1, now,
							"Pagamento confirmado para assinatura nao pendente (" + subscription.status() + ").", now));
					return payment.id();
				}

				invoiceRepository.save(invoice.markPaid(now));
				subscriptionRepository.save(subscription.activate(now));
			}

			webhookEventRepository.save(new WebhookEvent(
					UUID.randomUUID(), command.externalEventId(), command.provider(), command.eventType(),
					command.rawPayload(), WebhookProcessingStatus.PROCESSED, 1, now, null, now));
			return payment.id();
		});

		if (paymentIdToEvict != null) {
			cachePort.evictPaymentStatus(paymentIdToEvict);
		}
	}

	private static PaymentStatus mapEventType(String eventType) {
		if (eventType == null) {
			throw new DomainValidationException("Tipo de evento de webhook obrigatorio.");
		}
		return switch (eventType) {
			case "PAYMENT_PAID" -> PaymentStatus.PAID;
			case "PAYMENT_FAILED" -> PaymentStatus.FAILED;
			case "PAYMENT_EXPIRED" -> PaymentStatus.EXPIRED;
			default -> throw new DomainValidationException("Tipo de evento de webhook desconhecido: " + eventType);
		};
	}
}
