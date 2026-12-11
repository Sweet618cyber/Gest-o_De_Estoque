-- Toda saída precisa dizer para onde o item vai, qual o centro de custo e quem retirou.
ALTER TABLE movimentacao ADD COLUMN destino VARCHAR(150);
ALTER TABLE movimentacao ADD COLUMN centro_custo VARCHAR(60);
ALTER TABLE movimentacao ADD COLUMN responsavel VARCHAR(100);

CREATE INDEX idx_movimentacao_data ON movimentacao (criado_em);
