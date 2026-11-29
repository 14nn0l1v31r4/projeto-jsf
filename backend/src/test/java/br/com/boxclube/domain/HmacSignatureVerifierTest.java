package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.service.HmacSignatureVerifier;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HmacSignatureVerifierTest {

	private static final String SECRET = "test-webhook-hmac-secret-key-32bytes!";
	private static final String PAYLOAD = "{\"externalEventId\":\"evt-1\",\"externalTxId\":\"tx-1\",\"eventType\":\"PAYMENT_PAID\"}";

	@Test
	void shouldSignAndVerifyValidPayload() {
		String signature = HmacSignatureVerifier.sign(PAYLOAD, SECRET);
		assertThat(signature).hasSize(64).matches("[0-9a-f]{64}");
		assertThat(HmacSignatureVerifier.verify(PAYLOAD, signature, SECRET)).isTrue();
	}

	@Test
	void shouldRejectTamperedPayloadWrongSecretOrBlankSignature() {
		String signature = HmacSignatureVerifier.sign(PAYLOAD, SECRET);
		assertThat(HmacSignatureVerifier.verify(PAYLOAD + " ", signature, SECRET)).isFalse();
		assertThat(HmacSignatureVerifier.verify(PAYLOAD, signature, "other-secret-key-32-bytes-long!!")).isFalse();
		assertThat(HmacSignatureVerifier.verify(PAYLOAD, "deadbeef", SECRET)).isFalse();
		assertThat(HmacSignatureVerifier.verify(PAYLOAD, null, SECRET)).isFalse();
		assertThat(HmacSignatureVerifier.verify(PAYLOAD, "   ", SECRET)).isFalse();
		assertThat(HmacSignatureVerifier.verify(null, signature, SECRET)).isFalse();
	}

	@Test
	void shouldRejectNullPayloadOrBlankSecretOnSign() {
		assertThatThrownBy(() -> HmacSignatureVerifier.sign(null, SECRET))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> HmacSignatureVerifier.sign(PAYLOAD, "  "))
				.isInstanceOf(DomainValidationException.class);
	}
}
