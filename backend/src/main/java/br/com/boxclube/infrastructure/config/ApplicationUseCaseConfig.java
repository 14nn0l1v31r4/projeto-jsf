package br.com.boxclube.infrastructure.config;

import br.com.boxclube.application.port.out.*;
import br.com.boxclube.application.service.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties({GatewayProperties.class, JwtProperties.class})
public class ApplicationUseCaseConfig {

	@Bean
	Clock systemClock() {
		return Clock.systemUTC();
	}

	@Bean
	RestClient.Builder restClientBuilder() {
		return RestClient.builder();
	}

	@Bean
	AuthApplicationService authApplicationService(
			UserRepositoryPort userRepository,
			PasswordHasherPort passwordHasher,
			TokenServicePort tokenService,
			Clock clock
	) {
		return new AuthApplicationService(userRepository, passwordHasher, tokenService, clock);
	}

	@Bean
	CatalogApplicationService catalogApplicationService(
			CatalogRepositoryPort catalogRepository,
			PlanRepositoryPort planRepository,
			BoxItemRepositoryPort itemRepository,
			CatalogAndStatusCachePort cachePort
	) {
		return new CatalogApplicationService(catalogRepository, planRepository, itemRepository, cachePort);
	}

	@Bean
	CheckoutApplicationService checkoutApplicationService(
			UserRepositoryPort userRepository,
			CatalogRepositoryPort catalogRepository,
			PlanRepositoryPort planRepository,
			BoxItemRepositoryPort itemRepository,
			CouponRepositoryPort couponRepository,
			SubscriptionRepositoryPort subscriptionRepository,
			InvoiceRepositoryPort invoiceRepository,
			PaymentRepositoryPort paymentRepository,
			PaymentGatewayPort gatewayPort,
			IdempotencyPort idempotencyPort,
			TransactionRunnerPort transactionRunner,
			Clock clock
	) {
		return new CheckoutApplicationService(
				userRepository, catalogRepository, planRepository, itemRepository, couponRepository,
				subscriptionRepository, invoiceRepository, paymentRepository,
				gatewayPort, idempotencyPort, transactionRunner, clock);
	}

	@Bean
	SubscriptionManagementApplicationService subscriptionManagementApplicationService(
			SubscriptionRepositoryPort subscriptionRepository,
			CatalogRepositoryPort catalogRepository,
			PlanRepositoryPort planRepository,
			BoxItemRepositoryPort itemRepository,
			InvoiceRepositoryPort invoiceRepository,
			TransactionRunnerPort transactionRunner,
			Clock clock
	) {
		return new SubscriptionManagementApplicationService(
				subscriptionRepository, catalogRepository, planRepository, itemRepository, invoiceRepository, transactionRunner, clock);
	}

	@Bean
	PaymentQueryApplicationService paymentQueryApplicationService(
			PaymentRepositoryPort paymentRepository,
			CatalogAndStatusCachePort cachePort
	) {
		return new PaymentQueryApplicationService(paymentRepository, cachePort);
	}

	@Bean
	WebhookApplicationService webhookApplicationService(
			GatewayProperties gatewayProperties,
			WebhookQueuePort queuePort,
			WebhookEventRepositoryPort webhookEventRepository,
			PaymentRepositoryPort paymentRepository,
			InvoiceRepositoryPort invoiceRepository,
			SubscriptionRepositoryPort subscriptionRepository,
			CatalogAndStatusCachePort cachePort,
			TransactionRunnerPort transactionRunner,
			Clock clock
	) {
		return new WebhookApplicationService(
				gatewayProperties.webhookSecret(),
				queuePort, webhookEventRepository, paymentRepository,
				invoiceRepository, subscriptionRepository, cachePort, transactionRunner, clock);
	}
}
