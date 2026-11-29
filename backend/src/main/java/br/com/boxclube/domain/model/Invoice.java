package br.com.boxclube.domain.model;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.model.enums.InvoiceStatus;

import java.time.Instant;
import java.util.UUID;

public record Invoice(
		UUID id,
		UUID subscriptionId,
		UUID couponId,
		long subtotalCents,
		long discountCents,
		long totalCents,
		InvoiceStatus status,
		Instant dueAt,
		Instant paidAt,
		Instant createdAt
) {
	public static Invoice createOpen(
			UUID subscriptionId,
			UUID couponId,
			long subtotalCents,
			long discountCents,
			long totalCents,
			Instant dueAt,
			Instant now
	) {
		return new Invoice(
				UUID.randomUUID(),
				subscriptionId,
				couponId,
				subtotalCents,
				discountCents,
				totalCents,
				InvoiceStatus.OPEN,
				dueAt,
				null,
				now
		);
	}

	public Invoice markPaid(Instant paidAt) {
		if (status != InvoiceStatus.OPEN) {
			throw new BusinessRuleException("Apenas faturas abertas podem ser marcadas como pagas.");
		}
		return new Invoice(id, subscriptionId, couponId, subtotalCents, discountCents, totalCents, InvoiceStatus.PAID, dueAt, paidAt, createdAt);
	}

	public Invoice markVoid() {
		if (status != InvoiceStatus.OPEN) {
			throw new BusinessRuleException("Apenas faturas abertas podem ser anuladas.");
		}
		return new Invoice(id, subscriptionId, couponId, subtotalCents, discountCents, totalCents, InvoiceStatus.VOID, dueAt, paidAt, createdAt);
	}
}
