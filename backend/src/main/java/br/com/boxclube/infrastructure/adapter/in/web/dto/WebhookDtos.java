package br.com.boxclube.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public final class WebhookDtos {

	private WebhookDtos() {
	}

	public record GatewayWebhookPayload(
			@NotBlank String externalEventId,
			@NotBlank String provider,
			@NotBlank String externalTxId,
			@NotBlank String eventType
	) {
	}

	public record SimulatorTriggerRequest(
			@NotBlank
			@Pattern(regexp = "PAYMENT_PAID|PAYMENT_FAILED|PAYMENT_EXPIRED",
					message = "Evento deve ser PAYMENT_PAID, PAYMENT_FAILED ou PAYMENT_EXPIRED.")
			String eventType
	) {
	}
}
