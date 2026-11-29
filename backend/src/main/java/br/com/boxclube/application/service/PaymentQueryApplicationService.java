package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.GetPaymentStatusUseCase;
import br.com.boxclube.application.port.in.ListMyPaymentsUseCase;
import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.PaymentRepositoryPort;
import br.com.boxclube.domain.exception.ForbiddenAccessException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.enums.PaymentStatus;

import java.util.List;
import java.util.UUID;

public class PaymentQueryApplicationService implements GetPaymentStatusUseCase, ListMyPaymentsUseCase {

	private final PaymentRepositoryPort paymentRepository;
	private final CatalogAndStatusCachePort cachePort;

	public PaymentQueryApplicationService(
			PaymentRepositoryPort paymentRepository,
			CatalogAndStatusCachePort cachePort
	) {
		this.paymentRepository = paymentRepository;
		this.cachePort = cachePort;
	}

	@Override
	public Payment getPayment(UUID userId, UUID paymentId) {
		UUID ownerId = paymentRepository.findOwnerUserIdByPaymentId(paymentId)
				.orElseThrow(() -> new ResourceNotFoundException("Pagamento nao encontrado."));
		if (!ownerId.equals(userId)) {
			throw new ForbiddenAccessException("Acesso negado ao pagamento de outro usuario.");
		}
		return cachePort.getPaymentStatus(paymentId).orElseGet(() -> {
			Payment payment = paymentRepository.findById(paymentId)
					.orElseThrow(() -> new ResourceNotFoundException("Pagamento nao encontrado."));
			if (payment.status() != PaymentStatus.PENDING) {
				cachePort.putPaymentStatus(payment);
			}
			return payment;
		});
	}

	@Override
	public List<Payment> listByUser(UUID userId) {
		return paymentRepository.findAllByUserId(userId);
	}
}
