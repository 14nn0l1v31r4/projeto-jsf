package br.com.boxclube.domain.exception;

public class DomainValidationException extends RuntimeException {
	public DomainValidationException(String message) {
		super(message);
	}
}
