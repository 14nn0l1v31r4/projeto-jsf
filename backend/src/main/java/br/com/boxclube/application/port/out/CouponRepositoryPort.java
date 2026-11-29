package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.Coupon;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CouponRepositoryPort {
	Optional<Coupon> findByCode(String code);

	Coupon save(Coupon coupon);

	boolean tryIncrementUsage(UUID couponId, Instant now);
}
