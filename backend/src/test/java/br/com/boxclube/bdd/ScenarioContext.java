package br.com.boxclube.bdd;

import br.com.boxclube.infrastructure.adapter.in.web.dto.SubscriptionDtos.CheckoutResponse;
import io.cucumber.spring.ScenarioScope;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@ScenarioScope
public class ScenarioContext {

	public static final List<UUID> SEEDED_ITEMS = List.of(
			UUID.fromString("22222222-2222-2222-2222-222222222201"),
			UUID.fromString("22222222-2222-2222-2222-222222222202"),
			UUID.fromString("22222222-2222-2222-2222-222222222203"),
			UUID.fromString("22222222-2222-2222-2222-222222222204")
	);

	private String accessToken;
	private int lastHttpStatus;
	private CheckoutResponse lastCheckout;
	private CheckoutResponse secondCheckout;
	private String lastWebhookEventId;
	private String lastWebhookBody;
	private String lastWebhookSignature;

	public String getAccessToken() {
		return accessToken;
	}

	public void setAccessToken(String accessToken) {
		this.accessToken = accessToken;
	}

	public int getLastHttpStatus() {
		return lastHttpStatus;
	}

	public void setLastHttpStatus(int lastHttpStatus) {
		this.lastHttpStatus = lastHttpStatus;
	}

	public CheckoutResponse getLastCheckout() {
		return lastCheckout;
	}

	public void setLastCheckout(CheckoutResponse lastCheckout) {
		this.lastCheckout = lastCheckout;
	}

	public CheckoutResponse getSecondCheckout() {
		return secondCheckout;
	}

	public void setSecondCheckout(CheckoutResponse secondCheckout) {
		this.secondCheckout = secondCheckout;
	}

	public String getLastWebhookEventId() {
		return lastWebhookEventId;
	}

	public void setLastWebhookEventId(String lastWebhookEventId) {
		this.lastWebhookEventId = lastWebhookEventId;
	}

	public String getLastWebhookBody() {
		return lastWebhookBody;
	}

	public void setLastWebhookBody(String lastWebhookBody) {
		this.lastWebhookBody = lastWebhookBody;
	}

	public String getLastWebhookSignature() {
		return lastWebhookSignature;
	}

	public void setLastWebhookSignature(String lastWebhookSignature) {
		this.lastWebhookSignature = lastWebhookSignature;
	}
}
