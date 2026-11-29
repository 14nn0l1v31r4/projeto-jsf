package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.model.Coupon;
import br.com.boxclube.domain.model.Plan;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.service.PricingCalculator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingCalculatorTest {

	private final Instant now = Instant.parse("2026-11-28T12:00:00Z");
	private final Plan signature = new Plan(UUID.randomUUID(), "SIGNATURE", "Clube", "4 itens", 9990L, 101898L, 4, true);

	@Test
	void shouldCalculateMonthlyWithoutCoupon() {
		var result = PricingCalculator.calculate(signature, BillingCycle.MONTHLY, null, now);
		assertThat(result.subtotalCents()).isEqualTo(9990L);
		assertThat(result.discountCents()).isZero();
		assertThat(result.totalCents()).isEqualTo(9990L);
	}

	@Test
	void shouldCalculateAnnualWithValidCoupon() {
		Coupon coupon = new Coupon(UUID.randomUUID(), "BEMVINDO10", 10, 100, 5, now.plusSeconds(3600), true);
		var result = PricingCalculator.calculate(signature, BillingCycle.ANNUAL, coupon, now);
		assertThat(result.subtotalCents()).isEqualTo(101898L);
		assertThat(result.discountCents()).isEqualTo(10189L);
		assertThat(result.totalCents()).isEqualTo(91709L);
	}

	@Test
	void shouldEnforceMinimumTotalFloorOf100Cents() {
		Plan cheap = new Plan(UUID.randomUUID(), "MINI", "Mini", "1 item", 150L, 1500L, 1, true);
		Coupon huge = new Coupon(UUID.randomUUID(), "MAX90", 90, 10, 0, now.plusSeconds(3600), true);
		var result = PricingCalculator.calculate(cheap, BillingCycle.MONTHLY, huge, now);
		assertThat(result.subtotalCents()).isEqualTo(150L);
		assertThat(result.totalCents()).isEqualTo(100L);
		assertThat(result.discountCents()).isEqualTo(50L);
	}

	@Test
	void shouldAllowExactMinimumFloorWithoutTrimmingDiscount() {
		Plan exact = new Plan(UUID.randomUUID(), "EXACT", "Exact", "1 item", 200L, 2000L, 1, true);
		Coupon half = new Coupon(UUID.randomUUID(), "HALF50", 50, 10, 0, now.plusSeconds(3600), true);
		var result = PricingCalculator.calculate(exact, BillingCycle.MONTHLY, half, now);
		assertThat(result.discountCents()).isEqualTo(100L);
		assertThat(result.totalCents()).isEqualTo(100L);
	}

	@Test
	void shouldRejectInactivePlanExpiredCouponOrNullInputs() {
		Plan inactive = new Plan(UUID.randomUUID(), "OFF", "Off", "0", 1000L, 10000L, 1, false);
		Coupon expired = new Coupon(UUID.randomUUID(), "OLD", 10, 10, 0, now.minusSeconds(1), true);
		assertThatThrownBy(() -> PricingCalculator.calculate(signature, BillingCycle.MONTHLY, expired, now))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> PricingCalculator.calculate(inactive, BillingCycle.MONTHLY, null, now))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> PricingCalculator.calculate(null, BillingCycle.MONTHLY, null, now))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> PricingCalculator.calculate(signature, null, null, now))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> PricingCalculator.calculate(signature, BillingCycle.MONTHLY, null, null))
				.isInstanceOf(DomainValidationException.class);
	}
}
