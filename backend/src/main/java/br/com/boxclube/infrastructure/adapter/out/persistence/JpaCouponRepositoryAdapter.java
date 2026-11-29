package br.com.boxclube.infrastructure.adapter.out.persistence;

import br.com.boxclube.application.port.out.CouponRepositoryPort;
import br.com.boxclube.domain.model.Coupon;
import br.com.boxclube.infrastructure.adapter.out.persistence.mapper.DomainPersistenceMapper;
import br.com.boxclube.infrastructure.adapter.out.persistence.repository.SpringDataCouponRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
public class JpaCouponRepositoryAdapter implements CouponRepositoryPort {

	private final SpringDataCouponRepository repository;

	public JpaCouponRepositoryAdapter(SpringDataCouponRepository repository) {
		this.repository = repository;
	}

	@Override
	public Optional<Coupon> findByCode(String code) {
		return repository.findByCode(code).map(DomainPersistenceMapper::toDomain);
	}

	@Override
	public Coupon save(Coupon coupon) {
		return DomainPersistenceMapper.toDomain(repository.saveAndFlush(DomainPersistenceMapper.toEntity(coupon)));
	}

	@Override
	public boolean tryIncrementUsage(UUID couponId, Instant now) {
		return repository.tryIncrementUsage(couponId, now) > 0;
	}
}
