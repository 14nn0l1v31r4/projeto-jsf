package br.com.boxclube.application;

import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.PaymentRepositoryPort;
import br.com.boxclube.application.service.PaymentQueryApplicationService;
import br.com.boxclube.domain.exception.ForbiddenAccessException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentQueryApplicationServiceTest {

	@Mock
	private PaymentRepositoryPort paymentRepository;
	@Mock
	private CatalogAndStatusCachePort cachePort;

	private PaymentQueryApplicationService service;
	private final Instant now = Instant.parse("2026-11-28T12:00:00Z");

	@BeforeEach
	void setUp() {
		service = new PaymentQueryApplicationService(paymentRepository, cachePort);
	}

	@Test
	void shouldReturnCachedPaymentForOwnerAndLoadOnMiss() {
		UUID ownerId = UUID.randomUUID();
		Payment payment = Payment.createPending(
				UUID.randomUUID(), "k1", "SIM", "tx-1", PaymentMethod.PIX, 5990L, "qr", "url", now.plusSeconds(60), now);

		when(paymentRepository.findOwnerUserIdByPaymentId(payment.id())).thenReturn(Optional.of(ownerId));
		when(cachePort.getPaymentStatus(payment.id())).thenReturn(Optional.of(payment));
		assertThat(service.getPayment(ownerId, payment.id())).isEqualTo(payment);
		verify(paymentRepository, never()).findById(any());

		when(cachePort.getPaymentStatus(payment.id())).thenReturn(Optional.empty());
		when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
		assertThat(service.getPayment(ownerId, payment.id())).isEqualTo(payment);
		verify(cachePort).putPaymentStatus(payment);
	}

	@Test
	void shouldRejectForeignOwnerOrMissingPaymentAndListUserPayments() {
		UUID ownerId = UUID.randomUUID();
		UUID otherId = UUID.randomUUID();
		UUID paymentId = UUID.randomUUID();

		when(paymentRepository.findOwnerUserIdByPaymentId(paymentId)).thenReturn(Optional.of(ownerId));
		assertThatThrownBy(() -> service.getPayment(otherId, paymentId))
				.isInstanceOf(ForbiddenAccessException.class);
		verifyNoInteractions(cachePort);

		UUID missingId = UUID.randomUUID();
		when(paymentRepository.findOwnerUserIdByPaymentId(missingId)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.getPayment(ownerId, missingId))
				.isInstanceOf(ResourceNotFoundException.class);

		Payment p = Payment.createPending(
				UUID.randomUUID(), "k2", "SIM", "tx-2", PaymentMethod.PIX, 5990L, "qr", "url", now.plusSeconds(60), now);
		when(paymentRepository.findAllByUserId(ownerId)).thenReturn(List.of(p));
		assertThat(service.listByUser(ownerId)).containsExactly(p);
	}
}
