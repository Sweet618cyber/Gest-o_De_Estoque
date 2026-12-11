# Estoque Greca

Sistema de gestão de estoque: cadastro dos produtos com o link de compra de cada um, e o estoque (tudo contado em unidades).

```
backend/    API REST em Java 21 + Spring Boot (porta 8080)
frontend/   Telas em HTML + JavaScript puro (porta 5500)
```

## Como rodar

São dois programas, cada um no seu terminal.

**1. Backend (API)**: na pasta `backend`:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

Precisa das variáveis `DB_USER` e `DB_PASSWORD` do PostgreSQL. Sem o perfil `postgres`, usa um banco H2 local
(veja [backend/README.md](backend/README.md)).

**2. Frontend (telas)**: na pasta `frontend`:

```powershell
node servidor.js
```

Abra http://localhost:5500.

## Como as partes conversam

O frontend chama a API em `http://localhost:8080/api` (configurado em `frontend/js/config.js`).
O backend só aceita chamadas dos endereços listados em `app.cors.origens`
(`backend/src/main/resources/application.properties`). Se mudar a porta do frontend, atualize os dois.
