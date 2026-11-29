CREATE TABLE catalogs (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    tagline VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO catalogs (id, code, name, tagline, description, active) VALUES
('00000000-0000-0000-0000-000000000001', 'COFFEE_ROAST', 'Torra & Origem', 'Cafes especiais, drips e harmonizacoes sob demanda.', 'Microlotes brasileiros de torra fresca, metodos de extracao e acompanhamentos artesanais.', TRUE),
('00000000-0000-0000-0000-000000000002', 'DESK_STUDIO', 'Desk & Studio', 'Objetos tateis para foco, escrita e ambiente de trabalho.', 'Curadoria minimalista para estacao de trabalho: papelaria tecnica, organizacao e aroma de escritorio.', TRUE),
('00000000-0000-0000-0000-000000000003', 'GOURMET_CACAO', 'Gourmet & Cacau', 'Chocolates bean-to-bar, chas raros e ingredientes autorais.', 'Selecao gastronomica de pequenos produtores para pausas e degustacoes fora do obvio.', TRUE);

ALTER TABLE box_items ADD COLUMN catalog_id UUID REFERENCES catalogs(id);
UPDATE box_items SET catalog_id = '00000000-0000-0000-0000-000000000001' WHERE catalog_id IS NULL;
ALTER TABLE box_items ALTER COLUMN catalog_id SET NOT NULL;
CREATE INDEX idx_box_items_catalog ON box_items(catalog_id);

INSERT INTO box_items (id, catalog_id, sku, name, category, description, active) VALUES
('22222222-2222-2222-2222-222222222209', '00000000-0000-0000-0000-000000000002', 'DSK-NOTE-A5', 'Caderno Pontilhado A5 120g', 'PAPELARIA', 'Papel marfim de alta gramatura com abertura plana.', TRUE),
('22222222-2222-2222-2222-222222222210', '00000000-0000-0000-0000-000000000002', 'DSK-PEN-ALU', 'Caneta Gel Aluminio Fosco 0.5mm', 'PAPELARIA', 'Corpo anodizado grafite com escrita precisa.', TRUE),
('22222222-2222-2222-2222-222222222211', '00000000-0000-0000-0000-000000000002', 'DSK-ORG-CAB', 'Organizador de Cabos em Couro', 'ORGANIZACAO', 'Trio de presilhas magneticas para mesa limpa.', TRUE),
('22222222-2222-2222-2222-222222222212', '00000000-0000-0000-0000-000000000002', 'DSK-VLA-CED', 'Vela Aromatica Cedro e Ambar 140g', 'AMBIENTE', 'Cera vegetal com aroma amadeirado suave para foco.', TRUE),
('22222222-2222-2222-2222-222222222213', '00000000-0000-0000-0000-000000000002', 'DSK-COP-TER', 'Copo Termico Inox 350ml', 'ACESSORIO', 'Parede dupla fosca, mantem temperatura por 4h.', TRUE),
('22222222-2222-2222-2222-222222222214', '00000000-0000-0000-0000-000000000002', 'DSK-PAD-FLT', 'Descanso de Pulso em Feltro', 'ORGANIZACAO', 'Feltro de la industrial cinza chumbo antiderrapante.', TRUE),
('22222222-2222-2222-2222-222222222215', '00000000-0000-0000-0000-000000000003', 'GRM-CHC-70', 'Chocolate Bean-to-Bar 70% Bahia', 'CACAU', 'Cacau fino de origem unica com notas de nozes.', TRUE),
('22222222-2222-2222-2222-222222222216', '00000000-0000-0000-0000-000000000003', 'GRM-CHA-OOL', 'Cha Oolong Alta Montanha 60g', 'CHA', 'Folhas inteiras com notas florais e mel.', TRUE),
('22222222-2222-2222-2222-222222222217', '00000000-0000-0000-0000-000000000003', 'GRM-MAT-CER', 'Matcha Cerimonial Uji 50g', 'CHA', 'Moagem fina em pedra, umami equilibrado.', TRUE),
('22222222-2222-2222-2222-222222222218', '00000000-0000-0000-0000-000000000003', 'GRM-MEL-SIL', 'Mel Silvestre Florada de Cafe 220g', 'EMPORIO', 'Colheita artesanal nao pasteurizada.', TRUE),
('22222222-2222-2222-2222-222222222219', '00000000-0000-0000-0000-000000000003', 'GRM-AZT-TRF', 'Azeite Extravirgem Trufado 100ml', 'EMPORIO', 'Prensagem a frio com aroma de trufa negra.', TRUE),
('22222222-2222-2222-2222-222222222220', '00000000-0000-0000-0000-000000000003', 'GRM-INF-INX', 'Infusor de Cha Inox Microperfurado', 'ACESSORIO', 'Malha ultrafina com tampa de apoio para xicara.', TRUE);

ALTER TABLE subscriptions ADD COLUMN catalog_id UUID REFERENCES catalogs(id);
UPDATE subscriptions SET catalog_id = '00000000-0000-0000-0000-000000000001' WHERE catalog_id IS NULL;
ALTER TABLE subscriptions ALTER COLUMN catalog_id SET NOT NULL;

DROP INDEX uq_subscriptions_user_active_pending;
CREATE UNIQUE INDEX uq_subscriptions_user_catalog_active_pending
    ON subscriptions(user_id, catalog_id)
    WHERE status IN ('ACTIVE', 'PENDING_PAYMENT');
