-- Cada produto passa a ter um link de compra (ex.: Mouse sem fio = https://loja.com/mouse).
ALTER TABLE produto ADD COLUMN link_compra VARCHAR(500);

-- O cadastro de fornecedores (CPF/CNPJ) foi substituído pelos links de compra.
DROP TABLE fornecedor;
