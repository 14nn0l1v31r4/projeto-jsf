package br.com.boxclube.application.port.out;

import br.com.boxclube.domain.model.User;

public interface TokenServicePort {
	record IssuedToken(String token, long expiresInSeconds) {
	}

	IssuedToken generateToken(User user);
}
