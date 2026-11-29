package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.CancelSubscriptionUseCase;
import br.com.boxclube.application.port.in.ChangeSubscriptionPlanUseCase;
import br.com.boxclube.application.port.in.CreateSubscriptionCheckoutUseCase;
import br.com.boxclube.application.port.in.GetMySubscriptionUseCase;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.model.enums.BillingCycle;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionController {

	private final CreateSubscriptionCheckoutUseCase checkoutUseCase;
	private final GetMySubscriptionUseCase getMySubscriptionUseCase;
	private final ChangeSubscriptionPlanUseCase changePlanUseCase;
	private final CancelSubscriptionUseCase cancelUseCase;

	public SubscriptionController(
			CreateSubscriptionCheckoutUseCase checkoutUseCase,
			GetMySubscriptionUseCase getMySubscriptionUseCase,
			ChangeSubscriptionPlanUseCase changePlanUseCase,
			CancelSubscriptionUseCase cancelUseCase
	) {
		this.checkoutUseCase = checkoutUseCase;
		this.getMySubscriptionUseCase = getMySubscriptionUseCase;
		this.changePlanUseCase = changePlanUseCase;
		this.cancelUseCase = cancelUseCase;
	}

	@PostMapping("/checkout")
	@ResponseStatus(HttpStatus.CREATED)
	public CheckoutResponse checkout(
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Idempotency-Key") String idempotencyKey,
			@Valid @RequestBody CheckoutRequest request
	) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return CheckoutResponse.from(checkoutUseCase.checkout(
				new CreateSubscriptionCheckoutUseCase.CheckoutCommand(
						userId,
						idempotencyKey,
						request.catalogCode(),
						request.planCode(),
						parseEnum(BillingCycle.class, request.billingCycle(), "Ciclo de cobranca invalido."),
						request.itemIds(),
						request.couponCode(),
						parseEnum(PaymentMethod.class, request.paymentMethod(), "Metodo de pagamento invalido.")
				)
		));
	}

	@GetMapping
	public List<SubscriptionDetailsResponse> listMySubscriptions(@AuthenticationPrincipal Jwt jwt) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return getMySubscriptionUseCase.listMySubscriptions(userId).stream()
				.map(SubscriptionDetailsResponse::from)
				.toList();
	}

	@GetMapping("/me")
	public SubscriptionDetailsResponse mySubscription(@AuthenticationPrincipal Jwt jwt) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return SubscriptionDetailsResponse.from(getMySubscriptionUseCase.getMySubscription(userId));
	}

	@PatchMapping("/{id}/plan")
	public SubscriptionDetailsResponse changePlan(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID id,
			@Valid @RequestBody ChangePlanRequest request
	) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return SubscriptionDetailsResponse.from(changePlanUseCase.changePlan(
				new ChangeSubscriptionPlanUseCase.ChangePlanCommand(
						userId,
						id,
						request.newPlanCode(),
						parseEnum(BillingCycle.class, request.newBillingCycle(), "Ciclo de cobranca invalido."),
						request.newItemIds()
				)
		));
	}

	@PostMapping("/{id}/cancel")
	public SubscriptionStatusResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return SubscriptionStatusResponse.from(cancelUseCase.cancel(userId, id));
	}

	private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String errorMessage) {
		try {
			return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
		} catch (Exception ex) {
			throw new DomainValidationException(errorMessage);
		}
	}
}
