# LocalReady — Local Supplier Qualification Platform

Monorepo for the YZM303 term project.

```
.
├── backend/            Spring Boot 4 (Java 21, Maven) REST API
├── frontend/           React 19 + TypeScript + Vite
├── docker-compose.yml  PostgreSQL, Mailpit, backend, frontend
└── docs/               SRS, UML, design notes, test report, AI-use log
```

## Run everything with Docker

Requirements: Docker Desktop.

```bash
docker compose up --build
```

| Service  | URL                                 |
|----------|-------------------------------------|
| Frontend | http://localhost:3000               |
| Backend  | http://localhost:8080/api/health    |
| Mailpit  | http://localhost:8025 (caught mail) |
| Postgres | localhost:5432, db/user/pass `localready` |

## Local development

Start only the infrastructure in Docker, run the apps on your machine:

```bash
docker compose up db mailpit
```

Backend (needs JDK 21):

```bash
cd backend
./mvnw spring-boot:run      # http://localhost:8080
./mvnw test                 # tests use Testcontainers, Docker must be running
```

Frontend (needs Node 24):

```bash
cd frontend
npm install
npm run dev                 # http://localhost:5173, /api is proxied to :8080
npm run build
npm run lint
```

## Backend modules

Each module lives in its own package under `backend/src/main/java/com/localready/`:

| Package        | Responsibility |
|----------------|----------------|
| `auth`         | Spring Security, JWT, roles |
| `organization` | Organizations, users, supplier profiles, experience |
| `document`     | Upload, validation, file storage, expiry tracking |
| `criteria`     | Criteria sets, immutable versions, requirements |
| `evaluation`   | Rule engine: Factory Method creators, `RuleCatalog` Singleton |
| `assessment`   | Assessment lifecycle, results, decisions |
| `notification` | Abstract Factory: email and in-app notification families |
| `search`       | Supplier search and comparison |
| `shared`       | Configuration, `Clock`, error handling |

Database schema is managed by Flyway (`backend/src/main/resources/db/migration`).
Never edit a merged migration; add a new `V{n}__description.sql` file instead.

## Git workflow

- `main` is protected; work on `feature/<topic>` branches and open a pull request.
- At least one review before merge; CI must be green.
- Commit from your own account with meaningful messages, e.g. `feat(evaluation): add DocumentValidCreator`.
