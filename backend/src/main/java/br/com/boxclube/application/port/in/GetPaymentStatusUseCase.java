package br.com.boxclube.application.port.in;

import br.com.boxclube.domain.model.Payment;

import java.util.UUID;

public interface GetPaymentStatusUseCase {
	Payment getPayment(UUID userId, UUID paymentId);
}
