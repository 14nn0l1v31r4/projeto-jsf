package br.com.boxclube.infrastructure.adapter.in.web;

import br.com.boxclube.application.port.in.AuthenticateUserUseCase;
import br.com.boxclube.application.port.in.RegisterUserUseCase;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.AuthResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.LoginRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final RegisterUserUseCase registerUseCase;
	private final AuthenticateUserUseCase authenticateUseCase;

	public AuthController(RegisterUserUseCase registerUseCase, AuthenticateUserUseCase authenticateUseCase) {
		this.registerUseCase = registerUseCase;
		this.authenticateUseCase = authenticateUseCase;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
		return AuthResponse.from(registerUseCase.register(new RegisterUserUseCase.RegisterCommand(
				request.name(), request.email(), request.password(), request.cpf())));
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return AuthResponse.from(authenticateUseCase.authenticate(new AuthenticateUserUseCase.LoginCommand(
				request.email(), request.password())));
	}
}
