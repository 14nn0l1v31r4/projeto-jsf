package br.com.boxclube.application.port.in;

public interface EnqueuePaymentWebhookUseCase {
	record WebhookIngressCommand(
			String rawPayload,
			String signatureHeader,
			String externalEventId,
			String provider,
			String externalTxId,
			String eventType
	) {
	}

	void verifySignature(String rawPayload, String signatureHeader);

	void enqueue(WebhookIngressCommand command);
}
