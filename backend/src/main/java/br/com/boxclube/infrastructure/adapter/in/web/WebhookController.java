package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.EnqueuePaymentWebhookUseCase;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.infrastructure.adapter.in.web.dto.WebhookDtos.GatewayWebhookPayload;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

	private final EnqueuePaymentWebhookUseCase enqueueUseCase;
	private final JsonMapper jsonMapper;

	public WebhookController(EnqueuePaymentWebhookUseCase enqueueUseCase, JsonMapper jsonMapper) {
		this.enqueueUseCase = enqueueUseCase;
		this.jsonMapper = jsonMapper;
	}

	@PostMapping("/gateway")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void receiveGatewayWebhook(
			@RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
			@RequestBody String rawBody
	) {
		// Authenticate HMAC signature BEFORE parsing untrusted JSON input
		enqueueUseCase.verifySignature(rawBody, signature);

		GatewayWebhookPayload payload;
		try {
			payload = jsonMapper.readValue(rawBody, GatewayWebhookPayload.class);
		} catch (Exception ex) {
			throw new DomainValidationException("Payload de webhook invalido.");
		}
		if (payload == null
				|| isBlank(payload.externalEventId())
				|| isBlank(payload.externalTxId())
				|| isBlank(payload.eventType())) {
			throw new DomainValidationException("Campos obrigatorios de webhook ausentes ou vazios.");
		}
		enqueueUseCase.enqueue(new EnqueuePaymentWebhookUseCase.WebhookIngressCommand(
				rawBody,
				signature,
				payload.externalEventId().trim(),
				!isBlank(payload.provider()) ? payload.provider().trim() : "UNKNOWN",
				payload.externalTxId().trim(),
				payload.eventType().trim()
		));
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
