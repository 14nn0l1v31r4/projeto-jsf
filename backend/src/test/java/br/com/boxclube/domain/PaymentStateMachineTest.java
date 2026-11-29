package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.model.Payment;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.domain.model.enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentStateMachineTest {

	private final Instant now = Instant.parse("2026-11-28T12:00:00Z");

	private Payment pendingPayment() {
		return Payment.createPending(
				UUID.randomUUID(),
				"idem-1",
				"SIMULATED_HTTP",
				"tx-123",
				PaymentMethod.PIX,
				9990L,
				"000201PIX",
				"http://localhost:8089/checkout/tx-123",
				now.plusSeconds(1800),
				now
		);
	}

	@Test
	void shouldTransitionFromPendingToPaidFailedOrExpired() {
		Payment p1 = pendingPayment();
		Payment.TransitionResult r1 = p1.applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(30));
		assertThat(r1.changed()).isTrue();
		assertThat(r1.payment().status()).isEqualTo(PaymentStatus.PAID);
		assertThat(r1.payment().updatedAt()).isEqualTo(now.plusSeconds(30));

		Payment.TransitionResult r2 = pendingPayment().applyStatusTransition(PaymentStatus.FAILED, now.plusSeconds(40));
		assertThat(r2.changed()).isTrue();
		assertThat(r2.payment().status()).isEqualTo(PaymentStatus.FAILED);

		Payment.TransitionResult r3 = pendingPayment().applyStatusTransition(PaymentStatus.EXPIRED, now.plusSeconds(50));
		assertThat(r3.changed()).isTrue();
		assertThat(r3.payment().status()).isEqualTo(PaymentStatus.EXPIRED);
	}

	@Test
	void shouldBeIdempotentOnSameFinalStatus() {
		Payment paid = pendingPayment().applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(30)).payment();
		Payment.TransitionResult repeat = paid.applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(90));
		assertThat(repeat.changed()).isFalse();
		assertThat(repeat.payment().status()).isEqualTo(PaymentStatus.PAID);
		assertThat(repeat.payment().updatedAt()).isEqualTo(now.plusSeconds(30));
	}

	@Test
	void shouldRejectTransitionToPendingNullOrConflictingFinalState() {
		Payment pending = pendingPayment();
		assertThatThrownBy(() -> pending.applyStatusTransition(PaymentStatus.PENDING, now.plusSeconds(10)))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> pending.applyStatusTransition(null, now.plusSeconds(10)))
				.isInstanceOf(BusinessRuleException.class);

		Payment paid = pending.applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(10)).payment();
		assertThatThrownBy(() -> paid.applyStatusTransition(PaymentStatus.FAILED, now.plusSeconds(20)))
				.isInstanceOf(BusinessRuleException.class);

		Payment failed = pendingPayment().applyStatusTransition(PaymentStatus.FAILED, now.plusSeconds(10)).payment();
		assertThatThrownBy(() -> failed.applyStatusTransition(PaymentStatus.PAID, now.plusSeconds(20)))
				.isInstanceOf(BusinessRuleException.class);
	}
}
