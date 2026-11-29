Feature: Checkout de Assinatura BoxClube

  Scenario: Criar assinatura mensal com cupom valido e receber QR Code Pix
    Given um usuario autenticado no BoxClube
    When ele solicita checkout do plano "SIGNATURE" no ciclo "MONTHLY" com 2 itens e cupom "BEMVINDO10"
    Then a resposta HTTP deve ser 201
    And o pagamento criado deve ter status "PENDING" e desconto de 10 por cento

  Scenario: Rejeitar checkout com cupom expirado
    Given um usuario autenticado no BoxClube
    When ele solicita checkout do plano "ESSENTIAL" no ciclo "MONTHLY" com 2 itens e cupom "EXPIRADO50"
    Then a resposta HTTP deve ser 422

  Scenario: Rejeitar checkout quando quantidade de itens excede cota do plano
    Given um usuario autenticado no BoxClube
    When ele solicita checkout do plano "ESSENTIAL" no ciclo "MONTHLY" com 4 itens sem cupom
    Then a resposta HTTP deve ser 422

  Scenario: Garantir idempotencia ao reenviar checkout com a mesma Idempotency-Key
    Given um usuario autenticado no BoxClube
    When ele envia o mesmo checkout duas vezes com a mesma Idempotency-Key
    Then ambas as respostas devem retornar o mesmo paymentId e chamar o gateway apenas uma vez

  Scenario: Permitir que o mesmo usuario assine dois catalogos distintos simultaneamente
    Given um usuario autenticado no BoxClube
    When ele assina o catalogo "COFFEE_ROAST" e tambem o catalogo "DESK_STUDIO"
    Then o usuario possui 2 assinaturas listadas em seus catalogos
