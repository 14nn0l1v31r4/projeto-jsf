package br.com.boxclube.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.gateway")
public record GatewayProperties(
		@NotBlank String provider,
		@NotBlank String baseUrl,
		@NotBlank String apiKey,
		@NotBlank @Size(min = 32) String webhookSecret,
		boolean simulatorEnabled,
		@Positive int connectTimeoutMs,
		@Positive int readTimeoutMs
) {
}
