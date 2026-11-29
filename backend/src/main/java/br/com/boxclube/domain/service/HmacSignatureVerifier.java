package br.com.boxclube.domain.service;

import br.com.boxclube.domain.exception.DomainValidationException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class HmacSignatureVerifier {

	private static final String ALGORITHM = "HmacSHA256";

	private HmacSignatureVerifier() {
	}

	public static String sign(String payload, String secret) {
		if (payload == null) {
			throw new DomainValidationException("Payload obrigatorio para assinatura HMAC.");
		}
		if (secret == null || secret.isBlank()) {
			throw new DomainValidationException("Segredo HMAC obrigatorio.");
		}
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
			byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(raw);
		} catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Falha ao calcular assinatura HMAC-SHA256.", ex);
		}
	}

	public static boolean verify(String payload, String providedSignature, String secret) {
		if (payload == null || providedSignature == null || providedSignature.isBlank()
				|| secret == null || secret.isBlank()) {
			return false;
		}
		String expected = sign(payload, secret);
		return MessageDigest.isEqual(
				expected.getBytes(StandardCharsets.UTF_8),
				providedSignature.trim().getBytes(StandardCharsets.UTF_8)
		);
	}
}
