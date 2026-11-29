package br.com.boxclube.integration;

import br.com.boxclube.TestcontainersConfiguration;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.AuthResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.RegisterRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.PaymentDtos.PaymentResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.CheckoutRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.CheckoutResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.SubscriptionDetailsResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.WebhookDtos.SimulatorTriggerRequest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ApiSecurityAndFlowIT {

	private static WireMockServer wireMock;

	@LocalServerPort
	private int port;

	private RestClient client;

	@BeforeAll
	static void startWireMock() {
		wireMock = new WireMockServer(wireMockConfig().dynamicPort());
		wireMock.start();
	}

	@AfterAll
	static void stopWireMock() {
		if (wireMock != null) {
			wireMock.stop();
		}
	}

	@DynamicPropertySource
	static void overrideGatewayUrl(DynamicPropertyRegistry registry) {
		registry.add("app.gateway.base-url", () -> wireMock.baseUrl());
	}

	@BeforeEach
	void setUp() {
		wireMock.resetAll();
		client = RestClient.builder()
				.baseUrl("http://localhost:" + port)
				.defaultStatusHandler(status -> true, (req, res) -> {})
				.build();
	}

	@Test
	void shouldEnforceJwtIdorHmacIdempotencyAndAsyncWebhookActivation() throws InterruptedException {
		// 1. Unauthenticated call rejected with 401
		ResponseEntity<String> unauth = client.get().uri("/api/v1/payments").retrieve().toEntity(String.class);
		assertThat(unauth.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

		// 2. Register User A and User B, verify login + catalog + validation errors (400 not 500)
		String emailA = "alice-" + UUID.randomUUID() + "@test.com";
		AuthResponse userA = client.post().uri("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RegisterRequest("Alice", emailA, "Secret123!", "11032341882"))
				.retrieve().body(AuthResponse.class);
		AuthResponse loginA = client.post().uri("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.LoginRequest(emailA, "Secret123!"))
				.retrieve().body(AuthResponse.class);
		assertThat(loginA).isNotNull();
		assertThat(loginA.userId()).isEqualTo(userA.userId());

		// Password > 72 bytes -> 400 (not 500 BCrypt error)
		ResponseEntity<String> longPwd = client.post().uri("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RegisterRequest("Long", "long-" + UUID.randomUUID() + "@test.com", "a".repeat(73), "11032341882"))
				.retrieve().toEntity(String.class);
		assertThat(longPwd.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		// Malformed JSON & invalid UUID path -> 400 (not 500)
		ResponseEntity<String> badJson = client.post().uri("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.body("{broken-json")
				.retrieve().toEntity(String.class);
		assertThat(badJson.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		ResponseEntity<String> badUuid = client.get().uri("/api/v1/payments/not-a-uuid")
				.header("Authorization", "Bearer " + userA.accessToken())
				.retrieve().toEntity(String.class);
		assertThat(badUuid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		// Public catalog endpoints (multi-catalogs + filtered items)
		ResponseEntity<String> catalogsRes = client.get().uri("/api/v1/catalog/catalogs").retrieve().toEntity(String.class);
		ResponseEntity<String> plansRes = client.get().uri("/api/v1/catalog/plans").retrieve().toEntity(String.class);
		ResponseEntity<String> itemsRes = client.get().uri("/api/v1/catalog/items?catalogCode=DESK_STUDIO").retrieve().toEntity(String.class);
		assertThat(catalogsRes.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(catalogsRes.getBody()).contains("COFFEE_ROAST", "DESK_STUDIO", "GOURMET_CACAO");
		assertThat(plansRes.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(itemsRes.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(itemsRes.getBody()).contains("DSK-NOTE-A5").doesNotContain("CAF-MANT-250");

		AuthResponse userB = client.post().uri("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RegisterRequest("Bob", "bob-" + UUID.randomUUID() + "@test.com", "Secret123!", "52998224725"))
				.retrieve().body(AuthResponse.class);
		assertThat(userA).isNotNull();
		assertThat(userB).isNotNull();

		// 3. Stub WireMock gateway response
		String txId = "tx-it-" + UUID.randomUUID();
		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(okJson("""
						{
						  "provider": "SIMULATED_HTTP",
						  "externalTxId": "%s",
						  "qrCode": "000201PIXTEST",
						  "checkoutUrl": "http://mock/pay/%s",
						  "expiresAt": "2030-01-01T00:00:00Z"
						}
						""".formatted(txId, txId))));

		// 4. Checkout with Idempotency-Key + replay
		String idemKey = "idem-api-" + UUID.randomUUID();
		CheckoutRequest checkoutReq = new CheckoutRequest(
				"COFFEE_ROAST",
				"SIGNATURE",
				"MONTHLY",
				List.of(
						UUID.fromString("22222222-2222-2222-2222-222222222201"),
						UUID.fromString("22222222-2222-2222-2222-222222222202")
				),
				"BEMVINDO10",
				"PIX"
		);

		ResponseEntity<CheckoutResponse> first = client.post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + userA.accessToken())
				.header("Idempotency-Key", idemKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(checkoutReq)
				.retrieve().toEntity(CheckoutResponse.class);
		assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat(first.getBody()).isNotNull();
		assertThat(first.getBody().status()).isEqualTo("PENDING");
		assertThat(first.getBody().discountCents()).isEqualTo(999L);

		ResponseEntity<CheckoutResponse> replay = client.post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + userA.accessToken())
				.header("Idempotency-Key", idemKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(checkoutReq)
				.retrieve().toEntity(CheckoutResponse.class);
		assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat(replay.getBody().paymentId()).isEqualTo(first.getBody().paymentId());
		wireMock.verify(1, postRequestedFor(urlEqualTo("/gateway/payments")));

		// 5. IDOR prevention: User B cannot read User A's payment or cancel User A's subscription
		ResponseEntity<String> idorPayment = client.get().uri("/api/v1/payments/" + first.getBody().paymentId())
				.header("Authorization", "Bearer " + userB.accessToken())
				.retrieve().toEntity(String.class);
		assertThat(idorPayment.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

		ResponseEntity<String> idorCancel = client.post().uri("/api/v1/subscriptions/" + first.getBody().subscriptionId() + "/cancel")
				.header("Authorization", "Bearer " + userB.accessToken())
				.retrieve().toEntity(String.class);
		assertThat(idorCancel.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

		ResponseEntity<String> idorChangePlan = client.patch().uri("/api/v1/subscriptions/" + first.getBody().subscriptionId() + "/plan")
				.header("Authorization", "Bearer " + userB.accessToken())
				.contentType(MediaType.APPLICATION_JSON)
				.body(new br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.ChangePlanRequest(
						"ESSENTIAL", "MONTHLY", List.of(UUID.fromString("22222222-2222-2222-2222-222222222201"))))
				.retrieve().toEntity(String.class);
		assertThat(idorChangePlan.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

		// Cross-user same Idempotency-Key must NOT collide (User B succeeds with same key!)
		String txIdB = "tx-it-b-" + UUID.randomUUID();
		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(okJson("""
						{
						  "provider": "SIMULATED_HTTP",
						  "externalTxId": "%s",
						  "qrCode": "000201PIXB",
						  "checkoutUrl": "http://mock/pay/%s",
						  "expiresAt": "2030-01-01T00:00:00Z"
						}
						""".formatted(txIdB, txIdB))));
		ResponseEntity<CheckoutResponse> userBCheckout = client.post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + userB.accessToken())
				.header("Idempotency-Key", idemKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(checkoutReq)
				.retrieve().toEntity(CheckoutResponse.class);
		assertThat(userBCheckout.getStatusCode()).isEqualTo(HttpStatus.CREATED);

		// 6. Webhook with invalid HMAC signature (even with broken JSON) returns 401 before parsing
		ResponseEntity<String> badHmac = client.post().uri("/api/v1/webhooks/gateway")
				.header("X-Webhook-Signature", "invalid-hmac")
				.contentType(MediaType.APPLICATION_JSON)
				.body("{broken-untrusted-json")
				.retrieve().toEntity(String.class);
		assertThat(badHmac.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

		// Invalid simulator eventType returns 400
		ResponseEntity<String> badSim = client.post()
				.uri("/api/v1/dev/gateway-simulator/payments/" + txId + "/trigger")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new SimulatorTriggerRequest("INVALID_EVENT"))
				.retrieve().toEntity(String.class);
		assertThat(badSim.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

		// 7. Dev simulator triggers signed webhook -> RabbitMQ -> Payment PAID + Subscription ACTIVE
		ResponseEntity<Void> trigger = client.post()
				.uri("/api/v1/dev/gateway-simulator/payments/" + txId + "/trigger")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new SimulatorTriggerRequest("PAYMENT_PAID"))
				.retrieve().toBodilessEntity();
		assertThat(trigger.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

		String status = "PENDING";
		long deadline = System.currentTimeMillis() + 8000L;
		while (System.currentTimeMillis() < deadline && !"PAID".equals(status)) {
			PaymentResponse p = client.get().uri("/api/v1/payments/" + first.getBody().paymentId())
					.header("Authorization", "Bearer " + userA.accessToken())
					.retrieve().body(PaymentResponse.class);
			status = p != null ? p.status() : "PENDING";
			if (!"PAID".equals(status)) {
				Thread.sleep(200);
			}
		}
		assertThat(status).isEqualTo("PAID");

		SubscriptionDetailsResponse subDetails = client.get().uri("/api/v1/subscriptions/me")
				.header("Authorization", "Bearer " + userA.accessToken())
				.retrieve().body(SubscriptionDetailsResponse.class);
		assertThat(subDetails).isNotNull();
		assertThat(subDetails.status()).isEqualTo("ACTIVE");

		// Same user A subscribes simultaneously to a second catalog (DESK_STUDIO)
		String txIdStudio = "tx-it-studio-" + UUID.randomUUID();
		wireMock.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(okJson("""
						{
						  "provider": "SIMULATED_HTTP",
						  "externalTxId": "%s",
						  "qrCode": "000201PIXSTUDIO",
						  "checkoutUrl": "http://mock/pay/%s",
						  "expiresAt": "2030-01-01T00:00:00Z"
						}
						""".formatted(txIdStudio, txIdStudio))));
		ResponseEntity<CheckoutResponse> studioCheckout = client.post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + userA.accessToken())
				.header("Idempotency-Key", "idem-studio-" + UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.body(new CheckoutRequest(
						"DESK_STUDIO",
						"ESSENTIAL",
						"MONTHLY",
						List.of(UUID.fromString("22222222-2222-2222-2222-222222222209")),
						null,
						"PIX"
				))
				.retrieve().toEntity(CheckoutResponse.class);
		assertThat(studioCheckout.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat(studioCheckout.getBody().catalogCode()).isEqualTo("DESK_STUDIO");

		// GET /api/v1/subscriptions lists BOTH subscriptions for User A
		ResponseEntity<String> allSubsA = client.get().uri("/api/v1/subscriptions")
				.header("Authorization", "Bearer " + userA.accessToken())
				.retrieve().toEntity(String.class);
		assertThat(allSubsA.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(allSubsA.getBody()).contains("COFFEE_ROAST", "DESK_STUDIO");

		// List payments for User A
		ResponseEntity<String> paymentsList = client.get().uri("/api/v1/payments")
				.header("Authorization", "Bearer " + userA.accessToken())
				.retrieve().toEntity(String.class);
		assertThat(paymentsList.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(paymentsList.getBody()).contains(first.getBody().paymentId().toString());
	}
}
