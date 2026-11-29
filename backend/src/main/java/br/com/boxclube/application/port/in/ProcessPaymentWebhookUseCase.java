package br.com.boxclube.application.port.in;

public interface ProcessPaymentWebhookUseCase {
	record WebhookProcessCommand(
			String externalEventId,
			String provider,
			String externalTxId,
			String eventType,
			String rawPayload
	) {
	}

	void process(WebhookProcessCommand command);
}
