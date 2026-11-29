package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.GetPaymentStatusUseCase;
import br.com.boxclube.application.port.in.ListMyPaymentsUseCase;
import br.com.boxclube.infrastructure.adapter.in.web.dto.PaymentDtos.PaymentResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

	private final GetPaymentStatusUseCase getPaymentStatusUseCase;
	private final ListMyPaymentsUseCase listMyPaymentsUseCase;

	public PaymentController(
			GetPaymentStatusUseCase getPaymentStatusUseCase,
			ListMyPaymentsUseCase listMyPaymentsUseCase
	) {
		this.getPaymentStatusUseCase = getPaymentStatusUseCase;
		this.listMyPaymentsUseCase = listMyPaymentsUseCase;
	}

	@GetMapping("/{id}")
	public PaymentResponse getById(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return PaymentResponse.from(getPaymentStatusUseCase.getPayment(userId, id));
	}

	@GetMapping
	public List<PaymentResponse> listMine(@AuthenticationPrincipal Jwt jwt) {
		UUID userId = UUID.fromString(jwt.getSubject());
		return listMyPaymentsUseCase.listByUser(userId).stream().map(PaymentResponse::from).toList();
	}
}
