package br.com.boxclube.infrastructure.adapter.out.gateway;

import br.com.boxclube.application.port.out.PaymentGatewayPort;
import br.com.boxclube.domain.exception.GatewayIntegrationException;
import br.com.boxclube.infrastructure.config.GatewayProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class HttpPaymentGatewayAdapter implements PaymentGatewayPort {

	private final RestClient restClient;
	private final GatewayProperties properties;

	public HttpPaymentGatewayAdapter(RestClient.Builder restClientBuilder, GatewayProperties properties) {
		this.properties = properties;
		HttpClient httpClient = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(Duration.ofMillis(properties.connectTimeoutMs()))
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));

		this.restClient = restClientBuilder
				.baseUrl(properties.baseUrl())
				.requestFactory(requestFactory)
				.defaultHeader("X-Api-Key", properties.apiKey())
				.build();
	}

	@Override
	public GatewayChargeResponse createCharge(GatewayChargeRequest request) {
		try {
			GatewayPayloadResponse response = restClient.post()
					.uri("/gateway/payments")
					.contentType(MediaType.APPLICATION_JSON)
					.header("Idempotency-Key", request.idempotencyKey())
					.body(new GatewayPayloadRequest(
							request.invoiceId(),
							request.amountCents(),
							request.method().name(),
							request.customerName(),
							request.customerEmail(),
							request.customerCpf()
					))
					.retrieve()
					.body(GatewayPayloadResponse.class);

			if (response == null || response.externalTxId() == null || response.externalTxId().isBlank()) {
				throw new GatewayIntegrationException("Resposta invalida do gateway de pagamento.");
			}
			return new GatewayChargeResponse(
					response.provider() != null ? response.provider() : properties.provider(),
					response.externalTxId(),
					response.qrCode(),
					response.checkoutUrl(),
					response.expiresAt() != null ? response.expiresAt() : Instant.now().plusSeconds(1800)
			);
		} catch (GatewayIntegrationException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new GatewayIntegrationException("Falha ao comunicar com gateway de pagamento.", ex);
		}
	}

	private record GatewayPayloadRequest(
			UUID invoiceId,
			long amountCents,
			String method,
			String customerName,
			String customerEmail,
			String customerCpf
	) {
	}

	private record GatewayPayloadResponse(
			String provider,
			String externalTxId,
			String qrCode,
			String checkoutUrl,
			Instant expiresAt
	) {
	}
}
