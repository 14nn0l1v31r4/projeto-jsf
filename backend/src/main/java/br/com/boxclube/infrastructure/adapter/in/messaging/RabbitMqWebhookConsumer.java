package br.com.boxclube.infrastructure.adapter.in.messaging;

import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase;
import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase.WebhookProcessCommand;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.UnauthorizedAccessException;
import br.com.boxclube.infrastructure.adapter.out.messaging.WebhookQueueMessage;
import br.com.boxclube.infrastructure.config.RabbitMqConfig;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RabbitMqWebhookConsumer {

	private final ProcessPaymentWebhookUseCase processUseCase;

	public RabbitMqWebhookConsumer(ProcessPaymentWebhookUseCase processUseCase) {
		this.processUseCase = processUseCase;
	}

	@RabbitListener(queues = RabbitMqConfig.WEBHOOK_QUEUE)
	public void onWebhookReceived(WebhookQueueMessage message) {
		try {
			processUseCase.process(new WebhookProcessCommand(
					message.externalEventId(),
					message.provider(),
					message.externalTxId(),
					message.eventType(),
					message.rawPayload()
			));
		} catch (DomainValidationException | BusinessRuleException | UnauthorizedAccessException ex) {
			throw new AmqpRejectAndDontRequeueException("Non-retryable webhook error: " + ex.getMessage(), ex);
		}
	}
}
