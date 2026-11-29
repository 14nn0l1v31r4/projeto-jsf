package br.com.boxclube.application;

import br.com.boxclube.application.port.out.CatalogAndStatusCachePort;
import br.com.boxclube.application.port.out.PaymentRepositoryPort;
import br.com.boxclube.application.service.PaymentQueryApplicationService;
import br.com.boxclube.domain.exception.ForbiddenAccessException;
import br.com.boxclube.domain.exception.ResourceNotFoundException;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;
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
	void shouldReturnCachedPaymentForOwnerAndCacheOnlyTerminalStatusOnMiss() {
		UUID ownerId = UUID.randomUUID();
		Payment pendingPayment = Payment.createPending(
				UUID.randomUUID(), "k1", "SIM", "tx-1", PaymentMethod.PIX, 5990L, "qr", "url", now.plusSeconds(60), now);
		Payment paidPayment = pendingPayment.applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(10)).payment();

		when(paymentRepository.findOwnerUserIdByPaymentId(paidPayment.id())).thenReturn(Optional.of(ownerId));
		when(cachePort.getPaymentStatus(paidPayment.id())).thenReturn(Optional.of(paidPayment));
		assertThat(service.getPayment(ownerId, paidPayment.id())).isEqualTo(paidPayment);
		verify(paymentRepository, never()).findById(any());

		// PENDING must NOT be cached (prevents stale-PENDING cache-aside race with async webhook eviction)
		when(cachePort.getPaymentStatus(pendingPayment.id())).thenReturn(Optional.empty());
		when(paymentRepository.findById(pendingPayment.id())).thenReturn(Optional.of(pendingPayment));
		assertThat(service.getPayment(ownerId, pendingPayment.id())).isEqualTo(pendingPayment);
		verify(cachePort, never()).putPaymentStatus(pendingPayment);

		// Terminal status (PAID) IS immutable and cached on miss
		when(paymentRepository.findById(paidPayment.id())).thenReturn(Optional.of(paidPayment));
		assertThat(service.getPayment(ownerId, paidPayment.id())).isEqualTo(paidPayment);
		verify(cachePort).putPaymentStatus(paidPayment);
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
