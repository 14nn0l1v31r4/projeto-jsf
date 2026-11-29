package br.com.boxclube.domain.model;

import br.com.boxclube.domain.exception.BusinessRuleException;

import java.time.Instant;
import java.util.UUID;

public record Coupon(
		UUID id,
		String code,
		int discountPercent,
		int maxUses,
		int usedCount,
		Instant expiresAt,
		boolean active
) {
	public void validateUsable(Instant now) {
		if (!active) {
			throw new BusinessRuleException("Cupom inativo: " + code);
		}
		if (!expiresAt.isAfter(now)) {
			throw new BusinessRuleException("Cupom expirado: " + code);
		}
		if (usedCount >= maxUses) {
			throw new BusinessRuleException("Cupom esgotado: " + code);
		}
	}

	public long calculateDiscountCents(long subtotalCents) {
		return (subtotalCents * discountPercent) / 100L;
	}

	public Coupon incrementUsage(Instant now) {
		validateUsable(now);
		return new Coupon(id, code, discountPercent, maxUses, usedCount + 1, expiresAt, active);
	}
}
