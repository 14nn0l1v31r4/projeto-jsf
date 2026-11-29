package br.com.boxclube.integration;

import br.com.boxclube.application.port.out.PaymentGatewayPort;
import br.com.boxclube.domain.exception.GatewayIntegrationException;
import br.com.boxclube.domain.model.enums.PaymentMethod;
import br.com.boxclube.infrastructure.adapter.out.gateway.HttpPaymentGatewayAdapter;
import br.com.boxclube.infrastructure.config.GatewayProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpPaymentGatewayAdapterIT {

	private WireMockServer wireMock;
	private HttpPaymentGatewayAdapter adapter;

	@BeforeEach
	void setUp() {
		wireMock = new WireMockServer(wireMockConfig().dynamicPort());
		wireMock.start();
		GatewayProperties props = new GatewayProperties(
				"SIMULATED_HTTP",
				wireMock.baseUrl(),
				"test-api-key",
				"test-webhook-secret-32-bytes-long!",
				true,
				1000,
				500
		);
		adapter = new HttpPaymentGatewayAdapter(RestClient.builder(), props);
	}

	@AfterEach
	void tearDown() {
		if (wireMock != null) {
			wireMock.stop();
		}
	}

	@Test
	void shouldCreateChargeSuccessfullyViaHttpRestClient() {
		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.withHeader("X-Api-Key", equalTo("test-api-key"))
				.willReturn(okJson("""
						{
						  "provider": "SIMULATED_HTTP",
						  "externalTxId": "tx-wiremock-001",
						  "qrCode": "000201PIXWIREMOCK",
						  "checkoutUrl": "http://mock/checkout/tx-wiremock-001",
						  "expiresAt": "2026-11-28T15:00:00Z"
						}
						""")));

		var response = adapter.createCharge(new PaymentGatewayPort.GatewayChargeRequest(
				UUID.randomUUID(), "idem-wm-1", 9990L, PaymentMethod.PIX,
				"Alice", "alice@example.com", "11032341882"));

		assertThat(response.externalTxId()).isEqualTo("tx-wiremock-001");
		assertThat(response.qrCode()).isEqualTo("000201PIXWIREMOCK");
		assertThat(response.provider()).isEqualTo("SIMULATED_HTTP");
		wireMock.verify(1, postRequestedFor(urlEqualTo("/gateway/payments")));
	}

	@Test
	void shouldThrowGatewayIntegrationExceptionOnServerErrorOrTimeout() {
		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(serverError().withStatus(502).withBody("bad gateway")));

		var req = new PaymentGatewayPort.GatewayChargeRequest(
				UUID.randomUUID(), "idem-wm-2", 5990L, PaymentMethod.PIX,
				"Alice", "alice@example.com", "11032341882");

		assertThatThrownBy(() -> adapter.createCharge(req))
				.isInstanceOf(GatewayIntegrationException.class);

		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(okJson("{}").withFixedDelay(1200)));

		assertThatThrownBy(() -> adapter.createCharge(req))
				.isInstanceOf(GatewayIntegrationException.class);
	}
}
