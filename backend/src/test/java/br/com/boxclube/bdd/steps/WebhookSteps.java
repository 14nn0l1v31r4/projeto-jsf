package br.com.boxclube.bdd.steps;

import br.com.boxclube.bdd.ScenarioContext;
import br.com.boxclube.domain.service.HmacSignatureVerifier;
import br.com.boxclube.infrastructure.adapter.in.web.dto.PaymentDtos.PaymentResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.SubscriptionDetailsResponse;
import br.com.boxclube.infrastructure.adapter.in.web.dto.WebhookDtos.GatewayWebhookPayload;
import br.com.boxclube.infrastructure.config.GatewayProperties;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class WebhookSteps {

	@LocalServerPort
	private int port;

	private final ScenarioContext context;
	private final CheckoutSteps checkoutSteps;
	private final GatewayProperties gatewayProperties;
	private final JsonMapper jsonMapper;

	public WebhookSteps(
			ScenarioContext context,
			CheckoutSteps checkoutSteps,
			GatewayProperties gatewayProperties,
			JsonMapper jsonMapper
	) {
		this.context = context;
		this.checkoutSteps = checkoutSteps;
		this.gatewayProperties = gatewayProperties;
		this.jsonMapper = jsonMapper;
	}

	private RestClient client() {
		return RestClient.builder()
				.baseUrl("http://localhost:" + port)
				.defaultStatusHandler(status -> true, (req, res) -> {})
				.build();
	}

	@Given("uma assinatura pendente aguardando pagamento")
	public void createPendingSubscription() {
		checkoutSteps.authenticateNewUser();
		checkoutSteps.checkoutWithoutCoupon("ESSENTIAL", "MONTHLY", 2);
		assertThat(context.getLastHttpStatus()).isEqualTo(201);
	}

	@Given("uma assinatura ja ativada por webhook {string}")
	public void createAndActivateSubscription(String eventType) throws InterruptedException {
		createPendingSubscription();
		sendSignedWebhook(eventType);
		waitForPaymentStatus("PAID");
	}

	@When("o gateway envia webhook assinado de evento {string}")
	public void sendSignedWebhook(String eventType) {
		String eventId = "evt-bdd-" + UUID.randomUUID();
		GatewayWebhookPayload payload = new GatewayWebhookPayload(
				eventId, gatewayProperties.provider(), context.getLastCheckout().externalTxId(), eventType);
		String rawBody = jsonMapper.writeValueAsString(payload);
		String signature = HmacSignatureVerifier.sign(rawBody, gatewayProperties.webhookSecret());

		context.setLastWebhookEventId(eventId);
		context.setLastWebhookBody(rawBody);
		context.setLastWebhookSignature(signature);

		ResponseEntity<Void> res = client().post().uri("/api/v1/webhooks/gateway")
				.header("X-Webhook-Signature", signature)
				.contentType(MediaType.APPLICATION_JSON)
				.body(rawBody)
				.retrieve().toBodilessEntity();
		context.setLastHttpStatus(res.getStatusCode().value());
	}

	@When("o mesmo webhook com o mesmo externalEventId e reenviado")
	public void resendSameWebhook() throws InterruptedException {
		ResponseEntity<Void> res = client().post().uri("/api/v1/webhooks/gateway")
				.header("X-Webhook-Signature", context.getLastWebhookSignature())
				.contentType(MediaType.APPLICATION_JSON)
				.body(context.getLastWebhookBody())
				.retrieve().toBodilessEntity();
		assertThat(res.getStatusCode().value()).isEqualTo(202);
		Thread.sleep(600);
	}

	@When("um webhook e enviado com assinatura invalida")
	public void sendInvalidSignatureWebhook() {
		String rawBody = jsonMapper.writeValueAsString(new GatewayWebhookPayload(
				"evt-bad-" + UUID.randomUUID(), gatewayProperties.provider(),
				context.getLastCheckout().externalTxId(), "PAYMENT_PAID"));
		ResponseEntity<String> res = client().post().uri("/api/v1/webhooks/gateway")
				.header("X-Webhook-Signature", "assinatura-invalida")
				.contentType(MediaType.APPLICATION_JSON)
				.body(rawBody)
				.retrieve().toEntity(String.class);
		context.setLastHttpStatus(res.getStatusCode().value());
	}

	@Then("o pagamento deve transicionar para {string}")
	public void waitForPaymentStatus(String expectedStatus) throws InterruptedException {
		String status = null;
		long deadline = System.currentTimeMillis() + 15000L;
		while (System.currentTimeMillis() < deadline && !expectedStatus.equals(status)) {
			PaymentResponse p = client().get().uri("/api/v1/payments/" + context.getLastCheckout().paymentId())
					.header("Authorization", "Bearer " + context.getAccessToken())
					.retrieve().body(PaymentResponse.class);
			status = p != null ? p.status() : null;
			if (!expectedStatus.equals(status)) {
				Thread.sleep(200);
			}
		}
		assertThat(status).isEqualTo(expectedStatus);
	}

	@Then("a assinatura deve ficar com status {string}")
	public void assertSubscriptionStatus(String expectedStatus) {
		SubscriptionDetailsResponse details = client().get().uri("/api/v1/subscriptions/me")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.retrieve().body(SubscriptionDetailsResponse.class);
		assertThat(details).isNotNull();
		assertThat(details.status()).isEqualTo(expectedStatus);
	}

	@Then("a assinatura permanece {string} sem erros")
	public void assertSubscriptionRemains(String expectedStatus) {
		assertSubscriptionStatus(expectedStatus);
	}

	@Then("a assinatura permanece com status {string}")
	public void assertSubscriptionRemainsWithStatus(String expectedStatus) {
		assertSubscriptionStatus(expectedStatus);
	}

	@Then("a resposta HTTP do webhook deve ser {int}")
	public void assertWebhookHttpStatus(int expectedStatus) {
		assertThat(context.getLastHttpStatus()).isEqualTo(expectedStatus);
	}
}
