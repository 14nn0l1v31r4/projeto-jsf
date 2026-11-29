package br.com.boxclube.infrastructure.adapter.out.redis;

import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.domain.model.BoxItem;
import br.com.boxclube.domain.model.Catalog;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.Plan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class RedisCacheAdapter implements CatalogAndStatusCachePort {

	private static final Logger log = LoggerFactory.getLogger(RedisCacheAdapter.class);
	private static final String CATALOGS_KEY = "catalog:catalogs";
	private static final String PLANS_KEY = "catalog:plans";
	private static final String ITEMS_KEY = "catalog:items";
	private static final String PAYMENT_PREFIX = "payment:status:";
	private static final Duration CATALOG_TTL = Duration.ofMinutes(10);
	private static final Duration PAYMENT_TTL = Duration.ofSeconds(30);

	private final StringRedisTemplate redisTemplate;
	private final JsonMapper jsonMapper;

	public RedisCacheAdapter(StringRedisTemplate redisTemplate, JsonMapper jsonMapper) {
		this.redisTemplate = redisTemplate;
		this.jsonMapper = jsonMapper;
	}

	@Override
	public Optional<List<Catalog>> getActiveCatalogs() {
		try {
			String raw = redisTemplate.opsForValue().get(CATALOGS_KEY);
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			return Optional.of(jsonMapper.readValue(raw, new TypeReference<List<Catalog>>() {
			}));
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while reading cached catalogs: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void putActiveCatalogs(List<Catalog> catalogs) {
		try {
			redisTemplate.opsForValue().set(CATALOGS_KEY, jsonMapper.writeValueAsString(catalogs), CATALOG_TTL);
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while caching catalogs: {}", ex.getMessage());
		}
	}

	@Override
	public Optional<List<Plan>> getActivePlans() {
		try {
			String raw = redisTemplate.opsForValue().get(PLANS_KEY);
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			return Optional.of(jsonMapper.readValue(raw, new TypeReference<List<Plan>>() {
			}));
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while reading cached plans: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void putActivePlans(List<Plan> plans) {
		try {
			redisTemplate.opsForValue().set(PLANS_KEY, jsonMapper.writeValueAsString(plans), CATALOG_TTL);
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while caching plans: {}", ex.getMessage());
		}
	}

	@Override
	public Optional<List<BoxItem>> getActiveItems() {
		try {
			String raw = redisTemplate.opsForValue().get(ITEMS_KEY);
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			return Optional.of(jsonMapper.readValue(raw, new TypeReference<List<BoxItem>>() {
			}));
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while reading cached items: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void putActiveItems(List<BoxItem> items) {
		try {
			redisTemplate.opsForValue().set(ITEMS_KEY, jsonMapper.writeValueAsString(items), CATALOG_TTL);
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while caching items: {}", ex.getMessage());
		}
	}

	@Override
	public Optional<Payment> getPaymentStatus(UUID paymentId) {
		try {
			String raw = redisTemplate.opsForValue().get(PAYMENT_PREFIX + paymentId);
			if (raw == null || raw.isBlank()) {
				return Optional.empty();
			}
			return Optional.of(jsonMapper.readValue(raw, Payment.class));
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while reading payment status cache: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void putPaymentStatus(Payment payment) {
		try {
			redisTemplate.opsForValue().set(
					PAYMENT_PREFIX + payment.id(), jsonMapper.writeValueAsString(payment), PAYMENT_TTL);
		} catch (DataAccessException | JacksonException ex) {
			log.warn("Redis unavailable while caching payment status: {}", ex.getMessage());
		}
	}

	@Override
	public void evictPaymentStatus(UUID paymentId) {
		try {
			redisTemplate.delete(PAYMENT_PREFIX + paymentId);
		} catch (DataAccessException ex) {
			log.warn("Redis unavailable while evicting payment status cache for {}: {}", paymentId, ex.getMessage());
		}
	}
}
