INSERT INTO plans (id, code, name, description, monthly_price_cents, annual_price_cents, max_items, active) VALUES
('11111111-1111-1111-1111-111111111101', 'ESSENTIAL', 'Essencial', 'Selecao mensal curada com ate 2 itens especiais.', 5990, 61098, 2, TRUE),
('11111111-1111-1111-1111-111111111102', 'SIGNATURE', 'Clube', 'Box completo para entusiastas com ate 4 itens.', 9990, 101898, 4, TRUE),
('11111111-1111-1111-1111-111111111103', 'CONNOISSEUR', 'Reserva', 'Edicao premium com microlotes raros e ate 6 itens.', 14990, 152898, 6, TRUE);

INSERT INTO box_items (id, sku, name, category, description, active) VALUES
('22222222-2222-2222-2222-222222222201', 'CAF-MANT-250', 'Cafe Mantiqueira 250g', 'CAFE', 'Notas de chocolate amargo e caramelo.', TRUE),
('22222222-2222-2222-2222-222222222202', 'CAF-CERR-250', 'Cafe Cerrado Mineiro 250g', 'CAFE', 'Torra media com notas de avela.', TRUE),
('22222222-2222-2222-2222-222222222203', 'CAF-CAPI-250', 'Microlote Caparao 250g', 'CAFE', 'Notas frutadas de frutas vermelhas.', TRUE),
('22222222-2222-2222-2222-222222222204', 'DRIP-BOX-10', 'Kit Drip Coffee 10un', 'DRIP', 'Saches individuais para preparo rapido.', TRUE),
('22222222-2222-2222-2222-222222222205', 'FILT-V60-40', 'Filtros V60 02 (40un)', 'ACESSORIO', 'Papel japones para extracao limpa.', TRUE),
('22222222-2222-2222-2222-222222222206', 'SNK-COOK-120', 'Cookie Artesanal Cacau 120g', 'SNACK', 'Harmonizacao com torra media.', TRUE),
('22222222-2222-2222-2222-222222222207', 'SNK-BROW-150', 'Brownie de Cafe 150g', 'SNACK', 'Feito com espresso especial.', TRUE),
('22222222-2222-2222-2222-222222222208', 'CAN-CER-300', 'Caneca Ceramica BoxClube 300ml', 'ACESSORIO', 'Acabamento fosco artesanal.', TRUE);

INSERT INTO coupons (id, code, discount_percent, max_uses, used_count, expires_at, active) VALUES
('33333333-3333-3333-3333-333333333301', 'BEMVINDO10', 10, 1000, 0, '2030-12-31T23:59:59Z', TRUE),
('33333333-3333-3333-3333-333333333302', 'CLUBE20', 20, 50, 0, '2030-12-31T23:59:59Z', TRUE),
('33333333-3333-3333-3333-333333333303', 'EXPIRADO50', 50, 100, 0, '2025-01-01T00:00:00Z', TRUE);
