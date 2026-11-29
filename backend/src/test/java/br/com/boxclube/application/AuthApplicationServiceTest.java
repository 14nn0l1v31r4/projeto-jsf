package br.com.boxclube.application;

import br.com.boxclube.application.port.in.AuthenticateUserUseCase;
import br.com.boxclube.application.port.in.RegisterUserUseCase;
import br.com.boxclube.application.port.out.PasswordHasherPort;
import br.com.boxclube.application.port.out.TokenServicePort;
import br.com.boxclube.application.port.out.UserRepositoryPort;
import br.com.boxclube.application.service.AuthApplicationService;
import br.com.boxclube.domain.exception.BusinessRuleException;
import br.com.boxclube.domain.exception.DomainValidationException;
import br.com.boxclube.domain.exception.UnauthorizedAccessException;
import br.com.boxclube.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthApplicationServiceTest {

	@Mock
	private UserRepositoryPort userRepository;
	@Mock
	private PasswordHasherPort passwordHasher;
	@Mock
	private TokenServicePort tokenService;

	private final Instant fixedNow = Instant.parse("2026-11-28T12:00:00Z");
	private AuthApplicationService service;

	@BeforeEach
	void setUp() {
		service = new AuthApplicationService(
				userRepository, passwordHasher, tokenService, Clock.fixed(fixedNow, ZoneOffset.UTC));
	}

	@Test
	void shouldRegisterUserWithNormalizedCpfHashedPasswordAndJwt() {
		when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
		when(passwordHasher.hash("Secret123!")).thenReturn("$2a$10$hashed");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokenService.generateToken(any(User.class))).thenReturn(new TokenServicePort.IssuedToken("jwt-token", 3600L));

		var result = service.register(new RegisterUserUseCase.RegisterCommand(
				" Alice Silva ", "ALICE@Example.com", "Secret123!", "110.323.418-82"));

		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(captor.capture());
		User saved = captor.getValue();
		assertThat(saved.name()).isEqualTo("Alice Silva");
		assertThat(saved.email()).isEqualTo("alice@example.com");
		assertThat(saved.cpf()).isEqualTo("11032341882");
		assertThat(saved.passwordHash()).isEqualTo("$2a$10$hashed");
		assertThat(saved.createdAt()).isEqualTo(fixedNow);

		assertThat(result.accessToken()).isEqualTo("jwt-token");
		assertThat(result.expiresInSeconds()).isEqualTo(3600L);
		assertThat(result.userId()).isEqualTo(saved.id());
		assertThat(result.email()).isEqualTo("alice@example.com");
	}

	@Test
	void shouldRejectDuplicateEmailOrWeakPasswordOrInvalidCpf() {
		when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				"Dup", "dup@example.com", "Secret123!", "11032341882")))
				.isInstanceOf(BusinessRuleException.class);
		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				" ", "blank@example.com", "Secret123!", "11032341882")))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				"BadEmail", "invalid-email", "Secret123!", "11032341882")))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				"Short", "short@example.com", "1234567", "11032341882")))
				.isInstanceOf(DomainValidationException.class);
		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				"TooLong", "long@example.com", "a".repeat(73), "11032341882")))
				.isInstanceOf(DomainValidationException.class)
				.hasMessageContaining("72");
		assertThatThrownBy(() -> service.register(new RegisterUserUseCase.RegisterCommand(
				"BadCpf", "bad@example.com", "Secret123!", "11111111111")))
				.isInstanceOf(DomainValidationException.class);
	}

	@Test
	void shouldAcceptExactPasswordBoundaries8And72Bytes() {
		when(userRepository.existsByEmail(any())).thenReturn(false);
		when(passwordHasher.hash(any())).thenReturn("$hash");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokenService.generateToken(any(User.class))).thenReturn(new TokenServicePort.IssuedToken("jwt", 3600L));

		assertThat(service.register(new RegisterUserUseCase.RegisterCommand(
				"Min", "min@example.com", "12345678", "11032341882")).accessToken()).isEqualTo("jwt");
		assertThat(service.register(new RegisterUserUseCase.RegisterCommand(
				"Max", "max@example.com", "a".repeat(72), "52998224725")).accessToken()).isEqualTo("jwt");
	}

	@Test
	void shouldAuthenticateValidCredentialsAndRejectInvalidOnes() {
		User user = new User(UUID.randomUUID(), "Bob", "bob@example.com", "$hash", "52998224725", fixedNow);
		when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(user));
		when(passwordHasher.matches("Pass1234", "$hash")).thenReturn(true);
		when(passwordHasher.matches("Wrong", "$hash")).thenReturn(false);
		when(tokenService.generateToken(user)).thenReturn(new TokenServicePort.IssuedToken("bob-jwt", 3600L));

		var result = service.authenticate(new AuthenticateUserUseCase.LoginCommand("BOB@example.com", "Pass1234"));
		assertThat(result.accessToken()).isEqualTo("bob-jwt");
		assertThat(result.userId()).isEqualTo(user.id());

		assertThatThrownBy(() -> service.authenticate(new AuthenticateUserUseCase.LoginCommand("bob@example.com", "Wrong")))
				.isInstanceOf(UnauthorizedAccessException.class);

		when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.authenticate(new AuthenticateUserUseCase.LoginCommand("missing@example.com", "Pass1234")))
				.isInstanceOf(UnauthorizedAccessException.class);
	}
}
