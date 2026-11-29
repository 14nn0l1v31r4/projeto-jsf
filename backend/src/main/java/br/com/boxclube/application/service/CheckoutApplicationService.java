package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase;
import br.com.boxclube.application.port.out.*;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.*;
import br.com.boxclube.domain.service.PricingCalculator;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class CheckoutApplicationService implements CreateSubscriptionCheckoutUseCase {

	private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 100;
	private static final String DEFAULT_CATALOG_CODE = "COFFEE_ROAST";

	private final UserRepositoryPort userRepository;
	private final CatalogRepositoryPort catalogRepository;
	private final PlanRepositoryPort planRepository;
	private final BoxItemRepositoryPort itemRepository;
	private final CouponRepositoryPort couponRepository;
	private final SubscriptionRepositoryPort subscriptionRepository;
	private final InvoiceRepositoryPort invoiceRepository;
	private final PaymentRepositoryPort paymentRepository;
	private final PaymentGatewayPort gatewayPort;
	private final IdempotencyPort idempotencyPort;
	private final TransactionRunnerPort transactionRunner;
	private final Clock clock;

	public CheckoutApplicationService(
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
		this.userRepository = userRepository;
		this.catalogRepository = catalogRepository;
		this.planRepository = planRepository;
		this.itemRepository = itemRepository;
		this.couponRepository = couponRepository;
		this.subscriptionRepository = subscriptionRepository;
		this.invoiceRepository = invoiceRepository;
		this.paymentRepository = paymentRepository;
		this.gatewayPort = gatewayPort;
		this.idempotencyPort = idempotencyPort;
		this.transactionRunner = transactionRunner;
		this.clock = clock;
	}

	@Override
	public CheckoutResult checkout(CheckoutCommand command) {
		if (command == null || command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
			throw new DomainValidationException("Header Idempotency-Key obrigatorio.");
		}
		String idempotencyKey = command.idempotencyKey().trim();
		if (idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
			throw new DomainValidationException("Header Idempotency-Key excede 100 caracteres.");
		}
		Optional<CheckoutResult> cached = idempotencyPort.findCheckoutResult(command.userId(), idempotencyKey);
		if (cached.isPresent()) {
			return cached.get();
		}

		boolean lockAcquired = idempotencyPort.tryAcquireLock(command.userId(), idempotencyKey);
		if (!lockAcquired) {
			throw new BusinessRuleException("Checkout com esta Idempotency-Key ja esta em processamento.");
		}

		try {
			Optional<Payment> existingPayment = paymentRepository.findByUserIdAndIdempotencyKey(
					command.userId(), idempotencyKey);
			if (existingPayment.isPresent()) {
				CheckoutResult replayed = rebuildFromExistingPayment(existingPayment.get());
				idempotencyPort.saveCheckoutResult(command.userId(), idempotencyKey, replayed);
				return replayed;
			}

			Instant now = clock.instant();
			String normalizedCatalogCode = (command.catalogCode() == null || command.catalogCode().isBlank())
					? DEFAULT_CATALOG_CODE
					: command.catalogCode().trim().toUpperCase(Locale.ROOT);
			Catalog catalog = catalogRepository.findByCode(normalizedCatalogCode)
					.orElseThrow(() -> new ResourceNotFoundException("Catalogo nao encontrado: " + normalizedCatalogCode));

			if (subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(command.userId(), catalog.id())) {
				throw new BusinessRuleException("Usuario ja possui assinatura ativa ou pendente neste catalogo.");
			}
			User user = userRepository.findById(command.userId())
					.orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
			String normalizedPlanCode = command.planCode().trim().toUpperCase(Locale.ROOT);
			Plan plan = planRepository.findByCode(normalizedPlanCode)
					.orElseThrow(() -> new ResourceNotFoundException("Plano nao encontrado: " + normalizedPlanCode));

			validateItemListFormat(command.itemIds());
			Subscription draftSubscription = Subscription.createPending(
					user.id(), catalog, plan, command.billingCycle(), command.itemIds(), now);

			List<BoxItem> activeItems = itemRepository.findAllActiveByIds(command.itemIds());
			if (activeItems.size() != command.itemIds().size()) {
				throw new ResourceNotFoundException("Um ou mais itens selecionados sao invalidos ou inativos.");
			}
			boolean allMatchCatalog = activeItems.stream().allMatch(item -> catalog.id().equals(item.catalogId()));
			if (!allMatchCatalog) {
				throw new BusinessRuleException("Todos os itens selecionados devem pertencer ao catalogo " + catalog.code() + ".");
			}

			Coupon coupon = null;
			if (command.couponCode() != null && !command.couponCode().isBlank()) {
				String normalizedCoupon = command.couponCode().trim().toUpperCase(Locale.ROOT);
				coupon = couponRepository.findByCode(normalizedCoupon)
						.orElseThrow(() -> new ResourceNotFoundException("Cupom nao encontrado: " + normalizedCoupon));
			}

			PricingCalculator.PriceBreakdown pricing = PricingCalculator.calculate(
					plan, command.billingCycle(), coupon, now);
			Invoice draftInvoice = Invoice.createOpen(
					draftSubscription.id(),
					coupon != null ? coupon.id() : null,
					pricing.subtotalCents(),
					pricing.discountCents(),
					pricing.totalCents(),
					now.plus(30, ChronoUnit.MINUTES),
					now
			);

			PaymentGatewayPort.GatewayChargeResponse charge = gatewayPort.createCharge(
					new PaymentGatewayPort.GatewayChargeRequest(
							draftInvoice.id(),
							idempotencyKey,
							pricing.totalCents(),
							command.paymentMethod(),
							user.name(),
							user.email(),
							user.cpf()
					)
			);

			Coupon finalCoupon = coupon;
			CheckoutResult result = transactionRunner.executeInTransaction(() -> {
				if (subscriptionRepository.existsActiveOrPendingByUserIdAndCatalogId(command.userId(), catalog.id())) {
					throw new BusinessRuleException("Usuario ja possui assinatura ativa ou pendente neste catalogo.");
				}
				if (finalCoupon != null && !couponRepository.tryIncrementUsage(finalCoupon.id(), now)) {
					throw new BusinessRuleException("Cupom esgotado ou expirado: " + finalCoupon.code());
				}

				Subscription savedSub = subscriptionRepository.save(draftSubscription);
				Invoice savedInvoice = invoiceRepository.save(draftInvoice);
				Payment payment = Payment.createPending(
						savedInvoice.id(),
						idempotencyKey,
						charge.provider(),
						charge.externalTxId(),
						command.paymentMethod(),
						pricing.totalCents(),
						charge.qrCode(),
						charge.checkoutUrl(),
						charge.expiresAt(),
						now
				);
				Payment savedPayment = paymentRepository.save(payment);

				return new CheckoutResult(
						savedSub.id(),
						catalog.id(),
						catalog.code(),
						savedInvoice.id(),
						savedPayment.id(),
						savedPayment.externalTxId(),
						savedPayment.provider(),
						savedPayment.method(),
						savedPayment.status(),
						savedInvoice.subtotalCents(),
						savedInvoice.discountCents(),
						savedInvoice.totalCents(),
						savedPayment.qrCode(),
						savedPayment.checkoutUrl(),
						savedPayment.expiresAt()
				);
			});

			idempotencyPort.saveCheckoutResult(command.userId(), idempotencyKey, result);
			return result;
		} finally {
			idempotencyPort.releaseLock(command.userId(), idempotencyKey);
		}
	}

	private CheckoutResult rebuildFromExistingPayment(Payment payment) {
		Invoice invoice = invoiceRepository.findById(payment.invoiceId())
				.orElseThrow(() -> new ResourceNotFoundException("Fatura nao encontrada."));
		Subscription subscription = subscriptionRepository.findById(invoice.subscriptionId())
				.orElseThrow(() -> new ResourceNotFoundException("Assinatura nao encontrada."));
		Catalog catalog = catalogRepository.findById(subscription.catalogId())
				.orElseThrow(() -> new ResourceNotFoundException("Catalogo nao encontrado."));
		return new CheckoutResult(
				invoice.subscriptionId(),
				catalog.id(),
				catalog.code(),
				invoice.id(),
				payment.id(),
				payment.externalTxId(),
				payment.provider(),
				payment.method(),
				payment.status(),
				invoice.subtotalCents(),
				invoice.discountCents(),
				invoice.totalCents(),
				payment.qrCode(),
				payment.checkoutUrl(),
				payment.expiresAt()
		);
	}

	private static void validateItemListFormat(List<UUID> itemIds) {
		if (itemIds == null || itemIds.isEmpty()) {
			throw new DomainValidationException("Selecione ao menos um item para o box.");
		}
		if (itemIds.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Itens do box nao podem conter valores nulos.");
		}
		if (new HashSet<>(itemIds).size() != itemIds.size()) {
			throw new DomainValidationException("Itens duplicados nao sao permitidos no box.");
		}
	}
}
