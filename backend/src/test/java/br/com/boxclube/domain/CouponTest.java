package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.model.Coupon;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponTest {

	private final Instant now = Instant.parse("2026-11-28T12:00:00Z");

	@Test
	void shouldValidateUsableCouponAndIncrementUsage() {
		Coupon coupon = new Coupon(UUID.randomUUID(), "BEMVINDO10", 10, 2, 1, now.plusSeconds(1), true);

		coupon.validateUsable(now);
		assertThat(coupon.calculateDiscountCents(9990L)).isEqualTo(999L);

		Coupon incremented = coupon.incrementUsage(now);
		assertThat(incremented.usedCount()).isEqualTo(2);
		assertThat(incremented.code()).isEqualTo("BEMVINDO10");
		assertThatThrownBy(() -> incremented.validateUsable(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("esgotado");
	}

	@Test
	void shouldRejectExpiredCouponAtOrBeforeNow() {
		Coupon expiredBefore = new Coupon(UUID.randomUUID(), "OLD", 10, 10, 0, now.minusSeconds(1), true);
		Coupon expiredExact = new Coupon(UUID.randomUUID(), "EXACT", 10, 10, 0, now, true);

		assertThatThrownBy(() -> expiredBefore.validateUsable(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("expirado");
		assertThatThrownBy(() -> expiredExact.validateUsable(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("expirado");
	}

	@Test
	void shouldRejectInactiveOrExhaustedCoupon() {
		Coupon inactive = new Coupon(UUID.randomUUID(), "OFF", 10, 10, 0, now.plusSeconds(60), false);
		Coupon exhausted = new Coupon(UUID.randomUUID(), "FULL", 10, 5, 5, now.plusSeconds(60), true);

		assertThatThrownBy(() -> inactive.validateUsable(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("inativo");
		assertThatThrownBy(() -> exhausted.validateUsable(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("esgotado");
		assertThatThrownBy(() -> exhausted.incrementUsage(now))
				.isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("esgotado");
	}
}
