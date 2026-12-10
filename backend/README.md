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

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| GET | `/api/fornecedores?busca=&status=ativos\|inativos\|todos` | Lista |
| GET | `/api/fornecedores/{id}` | Busca um |
| POST | `/api/fornecedores` | Cria |
| PUT | `/api/fornecedores/{id}` | Edita |
| PATCH | `/api/fornecedores/{id}/status` | `{"ativo": false}` inativa, `true` reativa |
| GET | `/api/produtos?busca=&status=` | Lista |
| GET | `/api/produtos/{id}` | Busca um |
| GET | `/api/produtos/unidades` | Unidades aceitas |
| GET | `/api/produtos/categorias` | Categorias já usadas |
| POST | `/api/produtos` | Cria |
| PUT | `/api/produtos/{id}` | Edita (o código não muda) |
| PATCH | `/api/produtos/{id}/status` | Inativa ou reativa |

Não existe exclusão: fornecedores e produtos são **inativados**, para preservar o histórico.

### Erros

Sempre no formato:

```json
{ "mensagem": "Confira os campos destacados", "erros": { "documento": "CPF/CNPJ inválido" } }
```

- `400`: campo inválido ou JSON malformado
- `404`: registro não encontrado
- `422`: regra de negócio (ex.: CNPJ ou código repetido)

## Organização

Pacotes por funcionalidade em `src/main/java/com/greca/estoque`:

- `fornecedor/`: entidade, repositório, regras (service), API (controller) e os formatos de entrada/saída
- `produto/`: o mesmo, para produtos
- `shared/`: validação de CPF/CNPJ, tratamento de erros, CORS
