# Sistema de Controle Financeiro

Aplicação full stack para controle de receitas, despesas, categorias, metas, relatórios mensais e exportação.

## Stack

- Backend: Spring Boot 3, Spring Data JPA, Spring Security, JWT
- Banco: H2 no perfil `dev`, PostgreSQL no perfil `postgres`
- Exportação: PDF e Excel
- Frontend: React + Vite

## Acesso inicial

- Usuário: `admin`
- Senha: `admin123`

## Como rodar localmente

### Backend

```bash
mvn -Dmaven.repo.local=.m2repo test
mvn spring-boot:run
```

### Frontend React

```bash
cd frontend
npm install
npm run dev
```

Se o frontend estiver em outro host/porta, defina:

```bash
VITE_API_BASE_URL=http://localhost:8080
```

## PostgreSQL com Docker

```bash
docker compose up --build
```

Serviços:

- API: `http://localhost:8080`
- Frontend React: `http://localhost:3000` no Docker, ou `http://localhost:5173` quando rodar com `npm run dev`
- Adminer: `http://localhost:8081`

## Endpoints principais

- `POST /api/auth/login`
- `GET /api/dashboard/summary`
- `GET /api/reports/monthly`
- `GET /api/reports/export/monthly.pdf`
- `GET /api/reports/export/monthly.xlsx`
- CRUD de:
  - `/api/categories`
  - `/api/incomes`
  - `/api/expenses`
  - `/api/goals`

## Testes

```bash
mvn -Dmaven.repo.local=.m2repo test
```

## Notas

- O perfil padrão é `dev`.
- Para PostgreSQL, use `SPRING_PROFILES_ACTIVE=postgres`.
- A aplicação adiciona dados iniciais automaticamente no primeiro boot.
