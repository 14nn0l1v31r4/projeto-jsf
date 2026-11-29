package br.com.boxclube.domain;

import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.service.CpfValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CpfValidatorTest {

	@Test
	void shouldNormalizeAndAcceptValidCpfs() {
		assertThat(CpfValidator.normalizeAndValidate("110.323.418-82")).isEqualTo("11032341882");
		assertThat(CpfValidator.normalizeAndValidate("52998224725")).isEqualTo("52998224725");
		assertThat(CpfValidator.normalizeAndValidate("111.444.777-35")).isEqualTo("11144477735");
		// Valid CPF with check digit 0 (remainder < 2)
		assertThat(CpfValidator.normalizeAndValidate("12345678909")).isEqualTo("12345678909");
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"", "   ", "123", "123456789012",
			"00000000000", "11111111111", "99999999999",
			"52998224726", "52998224735", "12345678919", "abcdefghijk"
	})
	void shouldRejectInvalidCpfs(String invalidCpf) {
		assertThatThrownBy(() -> CpfValidator.normalizeAndValidate(invalidCpf))
				.isInstanceOf(DomainValidationException.class)
				.hasMessageContaining("CPF");
	}

	@Test
	void shouldRejectNullCpf() {
		assertThatThrownBy(() -> CpfValidator.normalizeAndValidate(null))
				.isInstanceOf(DomainValidationException.class);
	}
}
