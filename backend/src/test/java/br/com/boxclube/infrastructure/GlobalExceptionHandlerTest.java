package br.com.boxclube.infrastructure;

import br.com.boxclube.domain.exception.*;
import br.com.boxclube.infrastructure.adapter.in.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void shouldMapAllDomainExceptionsToRfc7807ProblemDetailStatuses() {
		ProblemDetail p400 = handler.handleDomainValidation(new DomainValidationException("CPF invalido."));
		assertThat(p400.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(p400.getDetail()).isEqualTo("CPF invalido.");

		ProblemDetail p401 = handler.handleUnauthorized(new UnauthorizedAccessException("Credenciais invalidas."));
		assertThat(p401.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());

		ProblemDetail p403 = handler.handleForbidden(new ForbiddenAccessException("Acesso negado."));
		assertThat(p403.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());

		ProblemDetail p404 = handler.handleNotFound(new ResourceNotFoundException("Nao encontrado."));
		assertThat(p404.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());

		ProblemDetail p422 = handler.handleBusinessRule(new BusinessRuleException("Cupom expirado."));
		assertThat(p422.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT.value());

		ProblemDetail p502 = handler.handleGateway(new GatewayIntegrationException("Gateway offline."));
		assertThat(p502.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY.value());

		ProblemDetail p500 = handler.handleUnexpected(new RuntimeException("secret sql detail"));
		assertThat(p500.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
		assertThat(p500.getDetail()).doesNotContain("secret sql detail");
	}
}
