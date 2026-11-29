package br.com.boxclube.application.service;

import br.com.boxclube.application.port.in.AuthenticateUserUseCase;
import br.com.boxclube.application.port.in.RegisterUserUseCase;
import br.com.boxclube.application.port.out.PasswordHasherPort;
import br.com.boxclube.application.port.out.TokenServicePort;
import br.com.boxclube.application.port.out.UserRepositoryPort;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.UnauthorizedAccessException;
import br.com.boxclube.domain.model.User;
import br.com.boxclube.domain.service.CpfValidator;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

public class AuthApplicationService implements RegisterUserUseCase, AuthenticateUserUseCase {

	private static final int MIN_PASSWORD_LENGTH = 8;
	private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

	private final UserRepositoryPort userRepository;
	private final PasswordHasherPort passwordHasher;
	private final TokenServicePort tokenService;
	private final Clock clock;

	public AuthApplicationService(
			UserRepositoryPort userRepository,
			PasswordHasherPort passwordHasher,
			TokenServicePort tokenService,
			Clock clock
	) {
		this.userRepository = userRepository;
		this.passwordHasher = passwordHasher;
		this.tokenService = tokenService;
		this.clock = clock;
	}

	@Override
	public AuthResult register(RegisterCommand command) {
		if (command == null || command.name() == null || command.name().isBlank()) {
			throw new DomainValidationException("Nome obrigatorio.");
		}
		if (command.email() == null || command.email().isBlank() || !command.email().contains("@")) {
			throw new DomainValidationException("E-mail invalido.");
		}
		if (command.password() == null || command.password().length() < MIN_PASSWORD_LENGTH) {
			throw new DomainValidationException("Senha deve ter ao menos 8 caracteres.");
		}
		if (command.password().getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
			throw new DomainValidationException("Senha deve ter no maximo 72 bytes.");
		}
		String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
		String normalizedCpf = CpfValidator.normalizeAndValidate(command.cpf());
		if (userRepository.existsByEmail(normalizedEmail)) {
			throw new BusinessRuleException("E-mail ja cadastrado.");
		}
		User user = new User(
				UUID.randomUUID(),
				command.name().trim(),
				normalizedEmail,
				passwordHasher.hash(command.password()),
				normalizedCpf,
				clock.instant()
		);
		User saved = userRepository.save(user);
		TokenServicePort.IssuedToken token = tokenService.generateToken(saved);
		return new AuthResult(token.token(), token.expiresInSeconds(), saved.id(), saved.name(), saved.email());
	}

	@Override
	public AuthResult authenticate(LoginCommand command) {
		if (command == null || command.email() == null || command.password() == null) {
			throw new UnauthorizedAccessException("Credenciais invalidas.");
		}
		String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
		User user = userRepository.findByEmail(normalizedEmail)
				.orElseThrow(() -> new UnauthorizedAccessException("Credenciais invalidas."));
		if (!passwordHasher.matches(command.password(), user.passwordHash())) {
			throw new UnauthorizedAccessException("Credenciais invalidas.");
		}
		TokenServicePort.IssuedToken token = tokenService.generateToken(user);
		return new AuthResult(token.token(), token.expiresInSeconds(), user.id(), user.name(), user.email());
	}
}
