package br.com.boxclube.domain.exception;

public class BusinessRuleException extends RuntimeException {
	public BusinessRuleException(String message) {
		super(message);
	}
}
