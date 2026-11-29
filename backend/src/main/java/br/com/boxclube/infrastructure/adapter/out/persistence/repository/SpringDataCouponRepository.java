package br.com.boxclube.infrastructure.adapter.out.persistence.repository;

import br.com.boxclube.infrastructure.adapter.out.persistence.entity.CouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataCouponRepository extends JpaRepository<CouponEntity, UUID> {
	Optional<CouponEntity> findByCode(String code);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			UPDATE CouponEntity c
			SET c.usedCount = c.usedCount + 1
			WHERE c.id = :id
			  AND c.active = true
			  AND c.expiresAt > :now
			  AND c.usedCount < c.maxUses
			""")
	int tryIncrementUsage(@Param("id") UUID id, @Param("now") Instant now);
}
