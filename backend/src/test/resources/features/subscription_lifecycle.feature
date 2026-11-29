Feature: Ciclo de Vida da Assinatura

  Scenario: Trocar plano ativo respeitando a cota de itens do novo plano
    Given uma assinatura ativa no plano "SIGNATURE" com 4 itens
    When o usuario altera para o plano "ESSENTIAL" enviando 2 itens
    Then a resposta HTTP deve ser 200
    And a assinatura ativa passa a ser do plano "ESSENTIAL"

  Scenario: Cancelar assinatura ativa ou pendente e anular fatura aberta
    Given uma assinatura pendente aguardando pagamento
    When o usuario cancela a assinatura
    Then a resposta HTTP deve ser 200
    And a assinatura fica com status "CANCELED"
