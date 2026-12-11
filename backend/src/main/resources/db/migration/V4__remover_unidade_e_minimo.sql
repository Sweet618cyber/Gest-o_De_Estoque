-- Tudo passa a ser contado em unidades e a situação é só "em estoque" / "sem estoque":
-- unidade de medida e estoque mínimo deixam de existir.
ALTER TABLE produto DROP COLUMN unidade;
ALTER TABLE produto DROP COLUMN estoque_minimo;
