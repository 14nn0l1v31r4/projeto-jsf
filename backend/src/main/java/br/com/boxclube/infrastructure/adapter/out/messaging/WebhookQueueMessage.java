package br.com.boxclube.infrastructure.adapter.out.messaging;

public record WebhookQueueMessage(
		String externalEventId,
		String provider,
		String externalTxId,
		String eventType,
		String rawPayload
) {
}
