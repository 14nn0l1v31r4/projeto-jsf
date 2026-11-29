package br.com.boxclube.domain.model;

import br.com.boxclube.domain.model.enums.WebhookProcessingStatus;

import java.time.Instant;
import java.util.UUID;

public record WebhookEvent(
		UUID id,
		String externalEventId,
		String provider,
		String eventType,
		String payloadJson,
		WebhookProcessingStatus status,
		int attempts,
		Instant processedAt,
		String errorMessage,
		Instant createdAt
) {
}
