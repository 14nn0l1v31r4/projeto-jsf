package br.com.boxclube.infrastructure.adapter.out.messaging;

import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase.WebhookProcessCommand;
import br.com.boxclube.application.port.out.WebhookQueuePort;
import br.com.boxclube.infrastructure.config.RabbitMqConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMqWebhookPublisher implements WebhookQueuePort {

	private final RabbitTemplate rabbitTemplate;

	public RabbitMqWebhookPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	@Override
	public void publish(WebhookProcessCommand command) {
		WebhookQueueMessage message = new WebhookQueueMessage(
				command.externalEventId(),
				command.provider(),
				command.externalTxId(),
				command.eventType(),
				command.rawPayload()
		);
		rabbitTemplate.convertAndSend(
				RabbitMqConfig.PAYMENT_EXCHANGE,
				RabbitMqConfig.WEBHOOK_ROUTING_KEY,
				message
		);
	}
}
