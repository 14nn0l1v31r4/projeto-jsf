package br.com.boxclube.bdd.steps;

import br.com.boxclube.bdd.ScenarioContext;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.ChangePlanRequest;
import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.SubscriptionDetailsResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class SubscriptionLifecycleSteps {

	@LocalServerPort
	private int port;

	private final ScenarioContext context;
	private final CheckoutSteps checkoutSteps;
	private final WebhookSteps webhookSteps;

	public SubscriptionLifecycleSteps(
			ScenarioContext context,
			CheckoutSteps checkoutSteps,
			WebhookSteps webhookSteps
	) {
		this.context = context;
		this.checkoutSteps = checkoutSteps;
		this.webhookSteps = webhookSteps;
	}

	private RestClient client() {
		return RestClient.builder()
				.baseUrl("http://localhost:" + port)
				.defaultStatusHandler(status -> true, (req, res) -> {})
				.build();
	}

	@Given("uma assinatura ativa no plano {string} com {int} itens")
	public void createActiveSubscription(String planCode, int itemCount) throws InterruptedException {
		checkoutSteps.authenticateNewUser();
		checkoutSteps.checkoutWithoutCoupon(planCode, "MONTHLY", itemCount);
		assertThat(context.getLastHttpStatus()).isEqualTo(201);
		webhookSteps.sendSignedWebhook("PAYMENT_PAID");
		webhookSteps.waitForPaymentStatus("PAID");
	}

	@When("o usuario altera para o plano {string} enviando {int} itens")
	public void changePlan(String newPlanCode, int itemCount) {
		ResponseEntity<String> res = client().patch()
				.uri("/api/v1/subscriptions/" + context.getLastCheckout().subscriptionId() + "/plan")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.contentType(MediaType.APPLICATION_JSON)
				.body(new ChangePlanRequest(newPlanCode, "MONTHLY", ScenarioContext.SEEDED_ITEMS.subList(0, itemCount)))
				.retrieve().toEntity(String.class);
		context.setLastHttpStatus(res.getStatusCode().value());
	}

	@When("o usuario cancela a assinatura")
	public void cancelSubscription() {
		ResponseEntity<String> res = client().post()
				.uri("/api/v1/subscriptions/" + context.getLastCheckout().subscriptionId() + "/cancel")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.retrieve().toEntity(String.class);
		context.setLastHttpStatus(res.getStatusCode().value());
	}

	@Then("a assinatura ativa passa a ser do plano {string}")
	public void assertActivePlanCode(String expectedPlanCode) {
		SubscriptionDetailsResponse details = client().get().uri("/api/v1/subscriptions/me")
				.header("Authorization", "Bearer " + context.getAccessToken())
				.retrieve().body(SubscriptionDetailsResponse.class);
		assertThat(details).isNotNull();
		assertThat(details.status()).isEqualTo("ACTIVE");
		assertThat(details.plan().code()).isEqualTo(expectedPlanCode);
	}

	@Then("a assinatura fica com status {string}")
	public void assertCanceledStatus(String expectedStatus) {
		webhookSteps.assertSubscriptionStatus(expectedStatus);
	}
}
