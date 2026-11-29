package br.com.boxclube.infrastructure.adapter.in.web.dto;

import br.com.boxclube.application.port.in.RegisterUserUseCase;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class AuthDtos {

	private AuthDtos() {
	}

	public record RegisterRequest(
			@NotBlank @Size(max = 120) String name,
			@NotBlank @Email @Size(max = 180) String email,
			@NotBlank @Size(min = 8, max = 72) String password,
			@NotBlank String cpf
	) {
	}

	public record LoginRequest(
			@NotBlank @Email String email,
			@NotBlank String password
	) {
	}

	public record AuthResponse(
			String accessToken,
			long expiresInSeconds,
			UUID userId,
			String name,
			String email
	) {
		public static AuthResponse from(RegisterUserUseCase.AuthResult result) {
			return new AuthResponse(
					result.accessToken(),
					result.expiresInSeconds(),
					result.userId(),
					result.name(),
					result.email()
			);
		}
	}
}
