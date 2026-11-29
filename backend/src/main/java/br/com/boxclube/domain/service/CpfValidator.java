package br.com.boxclube.domain.service;

import br.com.boxclube.domain.exception.DomainValidationException;

public final class CpfValidator {

	private CpfValidator() {
	}

	public static String normalizeAndValidate(String rawCpf) {
		if (rawCpf == null || rawCpf.isBlank()) {
			throw new DomainValidationException("CPF obrigatorio.");
		}
		String digits = rawCpf.replaceAll("\\D", "");
		if (digits.length() != 11 || allCharsEqual(digits)) {
			throw new DomainValidationException("CPF invalido.");
		}
		int firstDigit = calculateCheckDigit(digits, 9, 10);
		int secondDigit = calculateCheckDigit(digits, 10, 11);
		if (firstDigit != Character.digit(digits.charAt(9), 10)
				|| secondDigit != Character.digit(digits.charAt(10), 10)) {
			throw new DomainValidationException("CPF invalido.");
		}
		return digits;
	}

	private static boolean allCharsEqual(String digits) {
		char first = digits.charAt(0);
		for (int i = 1; i < digits.length(); i++) {
			if (digits.charAt(i) != first) {
				return false;
			}
		}
		return true;
	}

	private static int calculateCheckDigit(String digits, int length, int initialWeight) {
		int sum = 0;
		for (int i = 0; i < length; i++) {
			sum += Character.digit(digits.charAt(i), 10) * (initialWeight - i);
		}
		int remainder = sum % 11;
		return remainder < 2 ? 0 : 11 - remainder;
	}
}
