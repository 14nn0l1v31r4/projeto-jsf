package br.com.boxclube.application.port.in;

import java.util.UUID;

public interface RegisterUserUseCase {
	record RegisterCommand(String name, String email, String password, String cpf) {
	}

	record AuthResult(String accessToken, long expiresInSeconds, UUID userId, String name, String email) {
	}

	AuthResult register(RegisterCommand command);
}
