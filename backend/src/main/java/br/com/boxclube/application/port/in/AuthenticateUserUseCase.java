package br.com.boxclube.application.port.in;

public interface AuthenticateUserUseCase {
	record LoginCommand(String email, String password) {
	}

	RegisterUserUseCase.AuthResult authenticate(LoginCommand command);
}
