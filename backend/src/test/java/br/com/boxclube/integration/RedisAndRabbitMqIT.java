package br.com.boxclube.integration;

import br.com.boxclube.TestcontainersConfiguration;
import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutResult;
import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase.WebhookProcessCommand;
import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.IdempotencyPort;
import br.com.boxclube.application.port.out.WebhookQueuePort;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;
import br.com.boxclube.infrastructure.config.RabbitMqConfig;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RedisAndRabbitMqIT {

	@Autowired
	private IdempotencyPort idempotencyPort;
	@Autowired
	private CatalogAndStatusCachePort cachePort;
	@Autowired
	private WebhookQueuePort webhookQueuePort;
	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Test
	void shouldStoreAndRetrieveIdempotencyAndCacheAndRoutePoisonWebhookToDlq() throws InterruptedException {
		UUID userId = UUID.randomUUID();
		Instant now = Instant.now();
		CheckoutResult snapshot = new CheckoutResult(
				UUID.randomUUID(), UUID.randomUUID(), "COFFEE_ROAST", UUID.randomUUID(), UUID.randomUUID(),
				"tx-redis-1", "SIMULATED_HTTP", PaymentMethod.PIX, PaymentStatus.PENDING,
				9990L, 999L, 8991L, "qr", "http://pay", now.plusSeconds(1800));

		assertThat(idempotencyPort.findCheckoutResult(userId, "idem-redis")).isEmpty();
		idempotencyPort.saveCheckoutResult(userId, "idem-redis", snapshot);
		assertThat(idempotencyPort.findCheckoutResult(userId, "idem-redis")).contains(snapshot);

		Payment payment = Payment.createPending(
				UUID.randomUUID(), "k-redis", "SIM", "tx-cache", PaymentMethod.PIX,
				5990L, "qr", "http://url", now.plusSeconds(600), now);
		cachePort.putPaymentStatus(payment);
		assertThat(cachePort.getPaymentStatus(payment.id())).contains(payment);
		cachePort.evictPaymentStatus(payment.id());
		assertThat(cachePort.getPaymentStatus(payment.id())).isEmpty();

		// Publish webhook referencing unknown txId -> retries exhaust -> routed to DLQ
		String unknownEventId = "evt-poison-" + UUID.randomUUID();
		webhookQueuePort.publish(new WebhookProcessCommand(
				unknownEventId, "SIMULATED_HTTP", "tx-does-not-exist", "PAYMENT_PAID", "{}"));

		Message dlqMessage = null;
		long deadline = System.currentTimeMillis() + 8000L;
		while (System.currentTimeMillis() < deadline && dlqMessage == null) {
			dlqMessage = rabbitTemplate.receive(RabbitMqConfig.WEBHOOK_DLQ, 500L);
		}
		assertThat(dlqMessage).isNotNull();
		assertThat(new String(dlqMessage.getBody())).contains(unknownEventId);
	}
}
