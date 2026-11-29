package br.com.boxclube.infrastructure.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

	public static final String PAYMENT_EXCHANGE = "boxclube.payment.exchange";
	public static final String WEBHOOK_QUEUE = "boxclube.webhook.queue";
	public static final String WEBHOOK_ROUTING_KEY = "payment.webhook.received";

	public static final String PAYMENT_DLX = "boxclube.payment.dlx";
	public static final String WEBHOOK_DLQ = "boxclube.webhook.dlq";
	public static final String WEBHOOK_DLQ_ROUTING_KEY = "payment.webhook.dlq";

	@Bean
	DirectExchange paymentExchange() {
		return new DirectExchange(PAYMENT_EXCHANGE, true, false);
	}

	@Bean
	DirectExchange paymentDeadLetterExchange() {
		return new DirectExchange(PAYMENT_DLX, true, false);
	}

	@Bean
	Queue webhookQueue() {
		return QueueBuilder.durable(WEBHOOK_QUEUE)
				.withArgument("x-dead-letter-exchange", PAYMENT_DLX)
				.withArgument("x-dead-letter-routing-key", WEBHOOK_DLQ_ROUTING_KEY)
				.build();
	}

	@Bean
	Queue webhookDeadLetterQueue() {
		return QueueBuilder.durable(WEBHOOK_DLQ).build();
	}

	@Bean
	Binding webhookBinding(Queue webhookQueue, DirectExchange paymentExchange) {
		return BindingBuilder.bind(webhookQueue).to(paymentExchange).with(WEBHOOK_ROUTING_KEY);
	}

	@Bean
	Binding webhookDlqBinding(Queue webhookDeadLetterQueue, DirectExchange paymentDeadLetterExchange) {
		return BindingBuilder.bind(webhookDeadLetterQueue).to(paymentDeadLetterExchange).with(WEBHOOK_DLQ_ROUTING_KEY);
	}

	@Bean
	JacksonJsonMessageConverter jacksonJsonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}

	@Bean
	RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, JacksonJsonMessageConverter messageConverter) {
		RabbitTemplate template = new RabbitTemplate(connectionFactory);
		template.setMessageConverter(messageConverter);
		return template;
	}
}
