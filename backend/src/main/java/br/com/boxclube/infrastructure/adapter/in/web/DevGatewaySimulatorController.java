package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.EnqueuePaymentWebhookUseCase;
import br.com.boxclube.domain.service.HmacSignatureVerifier;
import br.com.boxclube.infrastructure.adapter.in.web.dto.WebhookDtos.GatewayWebhookPayload;
import br.com.boxclube.infrastructure.adapter.in.web.dto.WebhookDtos.SimulatorTriggerRequest;
import br.com.boxclube.infrastructure.config.GatewayProperties;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dev/gateway-simulator")
@ConditionalOnProperty(name = "app.gateway.simulator-enabled", havingValue = "true")
public class DevGatewaySimulatorController {

	private final EnqueuePaymentWebhookUseCase enqueueUseCase;
	private final GatewayProperties gatewayProperties;
	private final JsonMapper jsonMapper;

	public DevGatewaySimulatorController(
			EnqueuePaymentWebhookUseCase enqueueUseCase,
			GatewayProperties gatewayProperties,
			JsonMapper jsonMapper
	) {
		this.enqueueUseCase = enqueueUseCase;
		this.gatewayProperties = gatewayProperties;
		this.jsonMapper = jsonMapper;
	}

	@PostMapping("/payments/{externalTxId}/trigger")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void triggerWebhook(
			@PathVariable String externalTxId,
			@Valid @RequestBody SimulatorTriggerRequest request
	) {
		String externalEventId = "sim-evt-" + UUID.randomUUID();
		GatewayWebhookPayload payload = new GatewayWebhookPayload(
				externalEventId,
				gatewayProperties.provider(),
				externalTxId,
				request.eventType()
		);
		String rawBody = jsonMapper.writeValueAsString(payload);
		String validSignature = HmacSignatureVerifier.sign(rawBody, gatewayProperties.webhookSecret());

		enqueueUseCase.enqueue(new EnqueuePaymentWebhookUseCase.WebhookIngressCommand(
				rawBody,
				validSignature,
				externalEventId,
				gatewayProperties.provider(),
				externalTxId,
				request.eventType()
		));
	}
}
