package br.com.boxclube.infrastructure.adapter.out.persistence.entity;

import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
		name = "payments",
		uniqueConstraints = @UniqueConstraint(name = "uq_payments_user_idempotency", columnNames = {"user_id", "idempotency_key"})
)
public class PaymentEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "invoice_id", nullable = false)
	private UUID invoiceId;

	@Column(name = "idempotency_key", nullable = false, length = 100)
	private String idempotencyKey;

	@Column(nullable = false, length = 40)
	private String provider;

	@Column(name = "external_tx_id", nullable = false, unique = true, length = 120)
	private String externalTxId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentMethod method;

	@Column(name = "amount_cents", nullable = false)
	private long amountCents;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentStatus status;

	@Column(name = "qr_code", columnDefinition = "TEXT")
	private String qrCode;

	@Column(name = "checkout_url", columnDefinition = "TEXT")
	private String checkoutUrl;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected PaymentEntity() {
	}

	public PaymentEntity(
			UUID id, UUID userId, UUID invoiceId, String idempotencyKey, String provider, String externalTxId,
			PaymentMethod method, long amountCents, PaymentStatus status, String qrCode, String checkoutUrl,
			Instant expiresAt, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.userId = userId;
		this.invoiceId = invoiceId;
		this.idempotencyKey = idempotencyKey;
		this.provider = provider;
		this.externalTxId = externalTxId;
		this.method = method;
		this.amountCents = amountCents;
		this.status = status;
		this.qrCode = qrCode;
		this.checkoutUrl = checkoutUrl;
		this.expiresAt = expiresAt;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public UUID getInvoiceId() {
		return invoiceId;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public String getProvider() {
		return provider;
	}

	public String getExternalTxId() {
		return externalTxId;
	}

	public PaymentMethod getMethod() {
		return method;
	}

	public long getAmountCents() {
		return amountCents;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getQrCode() {
		return qrCode;
	}

	public String getCheckoutUrl() {
		return checkoutUrl;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
