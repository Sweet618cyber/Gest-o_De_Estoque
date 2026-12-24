# Backend (API REST)

Java 21 · Spring Boot 4 · Spring Data JPA · Flyway · PostgreSQL (ou H2 para testes rápidos).

## Rodar

Na pasta `backend`:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

A API fica em http://localhost:8080/api. Não precisa instalar o Maven: o `mvnw.cmd` baixa sozinho.

### Banco de dados

- **PostgreSQL** (perfil `postgres`): defina `DB_USER` e `DB_PASSWORD` (e `DB_URL`, se não for
  `jdbc:postgresql://localhost:5432/estoque`). A senha nunca fica gravada no código.
- **H2** (sem perfil): banco em arquivo em `backend/data/`, bom para testar sem PostgreSQL.
  Console em http://localhost:8080/h2-console (URL `jdbc:h2:file:./data/estoque`, usuário `sa`, sem senha).

As tabelas são criadas pelo Flyway, com os scripts de `src/main/resources/db/migration`.

## Testes

```powershell
.\mvnw.cmd test
```

## Login e perfis

- O login devolve um **JWT** (HS256). Toda chamada à API (menos `POST /api/auth/login`) precisa do cabeçalho `Authorization: Bearer <jwt>`; sem ele, nenhum módulo responde (401). O JWT vale 12 horas.
- O JWT leva o id do usuário (`sub`), nome, login, perfil e a versão dos tokens (`ver`). O backend confere a assinatura, a validade e, no banco, se o usuário continua ativo e se a versão bate: sair, inativar, trocar ou redefinir a senha aumentam a versão e derrubam os JWT antigos na hora.
- O segredo que assina os JWT vem da variável `JWT_SEGREDO` (mínimo de 32 caracteres). Sem ela, o backend sorteia um a cada início, e os logins caem quando ele reinicia. **Em produção, defina a variável.**
- **Primeiro acesso:** com o banco sem usuários, o backend cria o usuário `admin` com uma senha provisória sorteada. Ela aparece no log e fica em `data/senha-inicial-admin.txt`. Para escolher a senha, defina a variável `ADMIN_SENHA_INICIAL` antes de subir pela primeira vez.
- Senha provisória (do primeiro admin ou definida por um administrador) precisa ser trocada no próximo login; até lá a API recusa as outras chamadas (403).
- **ADMIN**: tudo. **COLABORADOR**: consulta produtos, faz entradas e saídas e vê os registros. Cadastrar/editar produtos, ajuste de inventário e usuários são só de ADMIN (403).
- 5 senhas erradas seguidas bloqueiam o login por 15 minutos (ou até o administrador redefinir a senha).
- As senhas ficam com hash BCrypt.
- O responsável de cada entrada/saída é o usuário logado.

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| GET | `/api/produtos?busca=&status=` | Lista |
| GET | `/api/produtos/{id}` | Busca um |
| GET | `/api/produtos/categorias` | Categorias já usadas |
| POST | `/api/produtos` | Cria: `{"codigo", "nome", "categoria", "linkCompra"}` (link opcional) |
| PUT | `/api/produtos/{id}` | Edita nome, categoria e link (o código não muda; link vazio remove) |
| PATCH | `/api/produtos/{id}/status` | Inativa ou reativa |
| PUT | `/api/produtos/{id}/link` | `{"link": "https://..."}` define o link de compra; vazio remove |
| POST | `/api/estoque/{produtoId}/entrada` | `{"quantidade", "custoUnitario"?, "observacao"}` soma ao saldo; com custo, recalcula o custo médio (sem custo, ele não muda). Quantidades inteiras |
| POST | `/api/estoque/{produtoId}/saida` | `{"quantidade", "destino", "centroCusto", "responsavel", "observacao"}` tira do saldo; destino, CC e responsável obrigatórios (não deixa ficar negativo) |
| POST | `/api/estoque/{produtoId}/ajuste` | `{"saldoContado", "observacao"}` inventário: o saldo passa a ser o contado (motivo obrigatório) |
| GET | `/api/estoque/{produtoId}/movimentacoes` | Histórico do produto, mais recente primeiro |
| GET | `/api/movimentacoes?tipo=todos\|entrada\|saida&busca=&de=AAAA-MM-DD&ate=AAAA-MM-DD` | Registro geral de entradas e saídas (até 500, mais recentes primeiro) |
| GET | `/api/painel` | Tela inicial: produtos ativos, sem estoque (até 8, com link de compra), entradas e saídas do mês, top 5 CCs do mês e as 8 últimas movimentações |
| POST | `/api/inventario` | `{"observacao", "itens": [{"produtoId", "saldoContado", "saldoNaTela"}]}` contagem de vários produtos de uma vez (tudo ou nada); só os com diferença viram ajuste. Recusa se o estoque mudou durante a contagem. Só ADMIN |
| GET | `/api/movimentacoes/exportar?tipo=&busca=&de=&ate=` | Mesmos filtros, em planilha do Excel (.xlsx) com 3 abas: registros, saídas por CC e informações do relatório (até 50.000 linhas) |
| GET | `/api/movimentacoes/sugestoes` | CCs e destinos já usados (para sugerir no formulário) |
| POST | `/api/auth/login` | `{"login", "senha"}` → `{"token" (JWT), "usuario"}`. Único endpoint sem login |
| POST | `/api/auth/logout` | Sai: invalida os JWT deste usuário |
| GET | `/api/auth/eu` | Dados de quem está logado |
| POST | `/api/auth/senha` | `{"senhaAtual", "novaSenha"}` troca a própria senha e devolve um JWT novo |
| GET/POST | `/api/usuarios` | Lista / cadastra `{"nome", "login", "perfil", "senha"}` (senha provisória). Só ADMIN |
| PUT | `/api/usuarios/{id}` | `{"nome", "perfil"}`. Só ADMIN |
| PATCH | `/api/usuarios/{id}/status` | `{"ativo": false}` inativa (derruba o login). Só ADMIN |
| POST | `/api/usuarios/{id}/senha` | `{"senha"}` define nova senha provisória. Só ADMIN |

Não existe exclusão: produtos são **inativados**, e movimentações nunca são apagadas nem editadas
(para corrigir um erro, faz-se um ajuste).

### Erros

Sempre no formato:

```json
{ "mensagem": "Confira os campos destacados", "erros": { "codigo": "Já existe um produto com este código" } }
```

- `400`: campo inválido ou JSON malformado
- `404`: registro não encontrado
- `409`: o produto foi alterado por outra pessoa ao mesmo tempo (recarregar e tentar de novo)
- `422`: regra de negócio (ex.: código repetido, link inválido, saldo insuficiente)

## Organização

Pacotes por funcionalidade em `src/main/java/com/greca/estoque`:

- `produto/`: entidade, repositório, regras (service), API (controller) e os formatos de entrada/saída, incluindo o link de compra
- `estoque/`: entradas, saídas, ajustes e o histórico (movimentações); é o único lugar que muda saldo e custo médio
- `shared/`: filtros, tratamento de erros, CORS
