package br.com.boxclube.domain.exception;

public class ForbiddenAccessException extends RuntimeException {
	public ForbiddenAccessException(String message) {
		super(message);
	}
}
