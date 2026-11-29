package br.com.boxclube.domain.service;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.model.Coupon;
import br.com.boxclube.domain.model.Plan;
import br.com.boxclube.domain.model.enums.BillingCycle;

import java.time.Instant;

public final class PricingCalculator {

	public static final long MIN_TOTAL_CENTS = 100L;

	public record PriceBreakdown(long subtotalCents, long discountCents, long totalCents) {
	}

	private PricingCalculator() {
	}

	public static PriceBreakdown calculate(Plan plan, BillingCycle cycle, Coupon coupon, Instant now) {
		if (plan == null || cycle == null || now == null) {
			throw new DomainValidationException("Plano, ciclo e data sao obrigatorios para calculo de preco.");
		}
		if (!plan.active()) {
			throw new BusinessRuleException("Plano inativo: " + plan.code());
		}
		long subtotal = plan.priceFor(cycle);
		long discount = 0L;
		if (coupon != null) {
			coupon.validateUsable(now);
			discount = coupon.calculateDiscountCents(subtotal);
		}
		long total = subtotal - discount;
		if (total < MIN_TOTAL_CENTS) {
			total = MIN_TOTAL_CENTS;
			discount = subtotal - total;
		}
		return new PriceBreakdown(subtotal, discount, total);
	}
}
