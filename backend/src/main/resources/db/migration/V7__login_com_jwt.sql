-- O login passa a usar JWT (token assinado que o próprio backend valida): não precisa mais da tabela de sessões.
DROP TABLE sessao;

-- Versão dos tokens do usuário: vai no JWT. Sair, inativar, trocar ou redefinir a senha aumentam a versão,
-- e os tokens antigos deixam de valer na hora.
ALTER TABLE usuario ADD COLUMN versao_token INT NOT NULL DEFAULT 0;
