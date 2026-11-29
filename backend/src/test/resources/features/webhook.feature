Feature: Processamento Assincrono de Webhooks de Pagamento

  Scenario: Ativar assinatura quando webhook assinado confirmar pagamento aprovado
    Given uma assinatura pendente aguardando pagamento
    When o gateway envia webhook assinado de evento "PAYMENT_PAID"
    Then o pagamento deve transicionar para "PAID"
    And a assinatura deve ficar com status "ACTIVE"

  Scenario: Ignorar webhook duplicado com mesmo externalEventId mantendo idempotencia
    Given uma assinatura ja ativada por webhook "PAYMENT_PAID"
    When o mesmo webhook com o mesmo externalEventId e reenviado
    Then a assinatura permanece "ACTIVE" sem erros

  Scenario: Rejeitar webhook com assinatura HMAC invalida
    Given uma assinatura pendente aguardando pagamento
    When um webhook e enviado com assinatura invalida
    Then a resposta HTTP do webhook deve ser 401

  Scenario: Marcar pagamento como falho sem ativar assinatura
    Given uma assinatura pendente aguardando pagamento
    When o gateway envia webhook assinado de evento "PAYMENT_FAILED"
    Then o pagamento deve transicionar para "FAILED"
    And a assinatura permanece com status "PENDING_PAYMENT"
