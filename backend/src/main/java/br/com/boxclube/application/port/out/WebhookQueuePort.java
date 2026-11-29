package br.com.boxclube.application.port.out;

import br.com.boxclube.application.port.in.ProcessPaymentWebhookUseCase.WebhookProcessCommand;

public interface WebhookQueuePort {
	void publish(WebhookProcessCommand command);
}
