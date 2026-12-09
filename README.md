# Estoque Greca

Sistema de gestão de estoque: fornecedores, produtos, compras (link) e estoque.

Java 21 · Spring Boot 4 · Spring Data JPA · Thymeleaf · Flyway · H2 (desenvolvimento) / PostgreSQL.

## Rodar

Na pasta `backend`:

```powershell
.\mvnw.cmd spring-boot:run
```

Abra http://localhost:8080. Não precisa instalar o Maven: o `mvnw.cmd` baixa sozinho na primeira vez.

Por padrão os dados ficam num banco H2 em `backend/data/`. Para ver as tabelas, use
http://localhost:8080/h2-console (URL `jdbc:h2:file:./data/estoque`, usuário `sa`, sem senha).

### Usar o PostgreSQL

1. Crie o banco: `CREATE DATABASE estoque;`
2. Defina as variáveis `DB_URL` (opcional), `DB_USER` e `DB_PASSWORD`.
3. Rode com o perfil `postgres`:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

## Testes

```powershell
.\mvnw.cmd test
```

## Organização

Pacotes por funcionalidade em `src/main/java/com/greca/estoque`:

- `fornecedor/`: cadastro de fornecedores (CPF/CNPJ único e válido, inclusive CNPJ alfanumérico)
- `produto/`: cadastro de produtos (código único e não editável; saldo e custo médio só mudam pelo estoque)
- `shared/`: validação de documentos, erros de regra de negócio e utilitários das telas

As tabelas são criadas pelos scripts em `src/main/resources/db/migration` (Flyway).
Nenhum cadastro é excluído: fornecedores e produtos são **inativados**, para preservar o histórico.
