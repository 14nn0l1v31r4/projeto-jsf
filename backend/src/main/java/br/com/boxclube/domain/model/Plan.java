package br.com.boxclube.domain.model;

import br.com.boxclube.domain.model.enums.BillingCycle;

import java.util.UUID;

public record Plan(
		UUID id,
		String code,
		String name,
		String description,
		long monthlyPriceCents,
		long annualPriceCents,
		int maxItems,
		boolean active
) {
	public long priceFor(BillingCycle cycle) {
		return cycle == BillingCycle.ANNUAL ? annualPriceCents : monthlyPriceCents;
	}
}
