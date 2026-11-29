package br.com.boxclube.bdd.steps;

import br.com.boxclube.bdd.CucumberSpringConfiguration;
import br.com.boxclube.bdd.ScenarioContext;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.AuthResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.AuthDtos.RegisterRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.CheckoutRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.CheckoutResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

public class CheckoutSteps {

	@LocalServerPort
	private int port;

	private final ScenarioContext context;
	private final JsonMapper jsonMapper;

	public CheckoutSteps(ScenarioContext context, JsonMapper jsonMapper) {
		this.context = context;
		this.jsonMapper = jsonMapper;
	}

	private RestClient client() {
		return RestClient.builder()
				.baseUrl("http://localhost:" + port)
				.defaultStatusHandler(status -> true, (req, res) -> {})
				.build();
	}

	private void stubGateway() {
		CucumberSpringConfiguration.WIREMOCK.resetAll();
		String txId = "tx-bdd-" + UUID.randomUUID();
		CucumberSpringConfiguration.WIREMOCK.stubFor(post(urlEqualTo("/gateway/payments"))
				.willReturn(okJson("""
						{
						  "provider": "SIMULATED_HTTP",
						  "externalTxId": "%s",
						  "qrCode": "000201PIXBDD",
						  "checkoutUrl": "http://mock/pay/%s",
						  "expiresAt": "2030-01-01T00:00:00Z"
						}
						""".formatted(txId, txId))));
	}

	@Given("um usuario autenticado no BoxClube")
	public void authenticateNewUser() {
		stubGateway();
		AuthResponse auth = client().post().uri("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RegisterRequest("Usuario BDD", "bdd-" + UUID.randomUUID() + "@test.com", "Secret123!", "11032341882"))
				.retrieve().body(AuthResponse.class);
		assertThat(auth).isNotNull();
		context.setAccessToken(auth.accessToken());
	}

	@When("ele solicita checkout do plano {string} no ciclo {string} com {int} itens e cupom {string}")
	public void checkoutWithCoupon(String planCode, String cycle, int itemCount, String coupon) {
		executeCheckout(planCode, cycle, itemCount, coupon, "idem-" + UUID.randomUUID());
	}

	@When("ele solicita checkout do plano {string} no ciclo {string} com {int} itens sem cupom")
	public void checkoutWithoutCoupon(String planCode, String cycle, int itemCount) {
		executeCheckout(planCode, cycle, itemCount, null, "idem-" + UUID.randomUUID());
	}

	@When("ele envia o mesmo checkout duas vezes com a mesma Idempotency-Key")
	public void sendDuplicateCheckout() {
		String key = "idem-dup-" + UUID.randomUUID();
		executeCheckout("ESSENTIAL", "MONTHLY", 2, null, key);
		CheckoutResponse first = context.getLastCheckout();
		executeCheckout("ESSENTIAL", "MONTHLY", 2, null, key);
		context.setSecondCheckout(context.getLastCheckout());
		context.setLastCheckout(first);
	}

	private void executeCheckout(String planCode, String cycle, int itemCount, String coupon, String idemKey) {
		List<UUID> items = ScenarioContext.SEEDED_ITEMS.subList(0, itemCount);
		ResponseEntity<String> res = client().post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.header("Idempotency-Key", idemKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(new CheckoutRequest("COFFEE_ROAST", planCode, cycle, items, coupon, "PIX"))
				.retrieve().toEntity(String.class);
		context.setLastHttpStatus(res.getStatusCode().value());
		if (res.getStatusCode().is2xxSuccessful() && res.getBody() != null) {
			context.setLastCheckout(jsonMapper.readValue(res.getBody(), CheckoutResponse.class));
		}
	}

	@When("ele assina o catalogo {string} e tambem o catalogo {string}")
	public void subscribeTwoCatalogs(String cat1, String cat2) {
		ResponseEntity<String> first = client().post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.header("Idempotency-Key", "idem-c1-" + UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.body(new CheckoutRequest(cat1, "ESSENTIAL", "MONTHLY",
						List.of(UUID.fromString("22222222-2222-2222-2222-222222222201")), null, "PIX"))
				.retrieve().toEntity(String.class);
		assertThat(first.getStatusCode().value()).isEqualTo(201);

		stubGateway();
		ResponseEntity<String> second = client().post().uri("/api/v1/subscriptions/checkout")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.header("Idempotency-Key", "idem-c2-" + UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.body(new CheckoutRequest(cat2, "ESSENTIAL", "MONTHLY",
						List.of(UUID.fromString("22222222-2222-2222-2222-222222222209")), null, "PIX"))
				.retrieve().toEntity(String.class);
		assertThat(second.getStatusCode().value()).isEqualTo(201);
	}

	@Then("o usuario possui {int} assinaturas listadas em seus catalogos")
	public void assertUserSubscriptionCount(int expectedCount) {
		ResponseEntity<String> res = client().get().uri("/api/v1/subscriptions")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.retrieve().toEntity(String.class);
		assertThat(res.getStatusCode().value()).isEqualTo(200);
		var list = jsonMapper.readTree(res.getBody());
		assertThat(list.size()).isEqualTo(expectedCount);
	}

	@Then("a resposta HTTP deve ser {int}")
	public void assertStatus(int expectedStatus) {
		assertThat(context.getLastHttpStatus()).isEqualTo(expectedStatus);
	}

	@Then("o pagamento criado deve ter status {string} e desconto de {int} por cento")
	public void assertPaymentPendingWithDiscount(String expectedStatus, int discountPercent) {
		CheckoutResponse checkout = context.getLastCheckout();
		assertThat(checkout).isNotNull();
		assertThat(checkout.status()).isEqualTo(expectedStatus);
		assertThat(checkout.discountCents()).isEqualTo((checkout.subtotalCents() * discountPercent) / 100L);
	}

	@Then("ambas as respostas devem retornar o mesmo paymentId e chamar o gateway apenas uma vez")
	public void assertIdempotentCheckout() {
		assertThat(context.getLastCheckout()).isNotNull();
		assertThat(context.getSecondCheckout()).isNotNull();
		assertThat(context.getSecondCheckout().paymentId()).isEqualTo(context.getLastCheckout().paymentId());
		CucumberSpringConfiguration.WIREMOCK.verify(1, postRequestedFor(urlEqualTo("/gateway/payments")));
	}
}
