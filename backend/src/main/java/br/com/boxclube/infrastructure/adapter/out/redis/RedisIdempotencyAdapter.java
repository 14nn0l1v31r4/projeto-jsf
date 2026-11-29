package br.com.boxclube.infrastructure.adapter.out.redis;

import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase.CheckoutResult;
import br.com.boxclube.application.port.out.IdempotencyPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Component
public class RedisIdempotencyAdapter implements IdempotencyPort {

	private static final Logger log = LoggerFactory.getLogger(RedisIdempotencyAdapter.class);
	private static final Duration RESULT_TTL = Duration.ofHours(24);
	private static final Duration LOCK_TTL = Duration.ofSeconds(30);
	private static final String RESULT_PREFIX = "idempotency:checkout:";
	private static final String LOCK_PREFIX = "idempotency:lock:";

	private final StringRedisTemplate redisTemplate;
	private final JsonMapper jsonMapper;

	public RedisIdempotencyAdapter(StringRedisTemplate redisTemplate, JsonMapper jsonMapper) {
		this.redisTemplate = redisTemplate;
		this.jsonMapper = jsonMapper;
	}

	@Override
	public Optional<CheckoutResult> findCheckoutResult(UUID userId, String idempotencyKey) {
		try {
			String raw = redisTemplate.opsForValue().get(RESULT_PREFIX + userId + ":" + idempotencyKey);
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			return Optional.of(jsonMapper.readValue(raw, CheckoutResult.class));
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while reading checkout idempotency cache; falling back to PostgreSQL: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void saveCheckoutResult(UUID userId, String idempotencyKey, CheckoutResult result) {
		try {
			String json = jsonMapper.writeValueAsString(result);
			redisTemplate.opsForValue().set(RESULT_PREFIX + userId + ":" + idempotencyKey, json, RESULT_TTL);
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while saving checkout idempotency cache: {}", ex.getMessage());
		}
	}

	@Override
	public boolean tryAcquireLock(UUID userId, String idempotencyKey) {
		try {
			Boolean acquired = redisTemplate.opsForValue()
					.setIfAbsent(LOCK_PREFIX + userId + ":" + idempotencyKey, "1", LOCK_TTL);
			return Boolean.TRUE.equals(acquired);
		} catch (DataAccessException ex) {
			log.warn("Redis unavailable while acquiring idempotency lock; relying on PostgreSQL unique constraint: {}", ex.getMessage());
			return true;
		}
	}

	@Override
	public void releaseLock(UUID userId, String idempotencyKey) {
		try {
			redisTemplate.delete(LOCK_PREFIX + userId + ":" + idempotencyKey);
		} catch (DataAccessException ex) {
			log.warn("Redis unavailable while releasing idempotency lock: {}", ex.getMessage());
		}
	}
}
