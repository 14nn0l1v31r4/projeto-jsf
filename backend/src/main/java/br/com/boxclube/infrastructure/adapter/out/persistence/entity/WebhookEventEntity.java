package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import br.com.boxclube.domain.model.enums.WebhookProcessingStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_events")
public class WebhookEventEntity {

	@Id
	private UUID id;

	@Column(name = "external_event_id", nullable = false, unique = true, length = 120)
	private String externalEventId;

	@Column(nullable = false, length = 40)
	private String provider;

	@Column(name = "event_type", nullable = false, length = 60)
	private String eventType;

	@Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
	private String payloadJson;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private WebhookProcessingStatus status;

	@Column(nullable = false)
	private int attempts;

	@Column(name = "processed_at")
	private Instant processedAt;

	@Column(name = "error_message", columnDefinition = "TEXT")
	private String errorMessage;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected WebhookEventEntity() {
	}

	public WebhookEventEntity(UUID id, String externalEventId, String provider, String eventType,
			String payloadJson, WebhookProcessingStatus status, int attempts, Instant processedAt,
			String errorMessage, Instant createdAt) {
		this.id = id;
		this.externalEventId = externalEventId;
		this.provider = provider;
		this.eventType = eventType;
		this.payloadJson = payloadJson;
		this.status = status;
		this.attempts = attempts;
		this.processedAt = processedAt;
		this.errorMessage = errorMessage;
		this.createdAt = createdAt;
	}

	public UUID getId() {
		return id;
	}

	public String getExternalEventId() {
		return externalEventId;
	}

	public String getProvider() {
		return provider;
	}

	public String getEventType() {
		return eventType;
	}

	public String getPayloadJson() {
		return payloadJson;
	}

	public WebhookProcessingStatus getStatus() {
		return status;
	}

	public int getAttempts() {
		return attempts;
	}

	public Instant getProcessedAt() {
		return processedAt;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
