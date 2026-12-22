# LocalReady — Local Supplier Qualification Platform

Monorepo for the YZM303 term project. Local suppliers prove they are ready to work with a buyer: they upload their documents, the buyer defines the criteria, and every decision comes with its reasons.

- **What it does:** [requirements (SRS)](docs/requirements/srs.md), [use cases](docs/uml/use-cases.md)
- **How it is built:** [design patterns](docs/design/design-patterns.md), [module contracts](docs/design/shared-contracts.md)
- **All documents:** [docs/README.md](docs/README.md)

```
.
├── backend/            Spring Boot 4 (Java 21, Maven) REST API
├── frontend/           React 19 + TypeScript + Vite
├── docker-compose.yml  PostgreSQL, Mailpit, backend, frontend
└── docs/               SRS, UML, design notes, test report, AI-use log
```

## Run everything with Docker

Requirements: Git and Docker Desktop. Docker Desktop must be running.

```bash
git clone https://github.com/oksuzdogukan/yzm303_project.git
cd yzm303_project
docker compose up --build
```

The first build downloads all dependencies and takes several minutes. The database schema is created at startup. The application is ready when http://localhost:8080/api/health answers `"status":"UP"`.

| Service  | URL                                 |
|----------|-------------------------------------|
| Frontend | http://localhost:3000               |
| Backend  | http://localhost:8080/api/health    |
| Mailpit  | http://localhost:8025 (caught mail) |
| Postgres | localhost:5432, db/user/pass `localready` |

Stop with `Ctrl+C` or `docker compose down`. The data stays. `docker compose down -v` also **deletes the database and all uploaded files**.

### First steps

Nobody is registered in a new database except the admin. To see the whole flow:

1. **Buyer:** open http://localhost:3000 and choose *Register*. Register a buyer company.
2. Under *My team*, add a reviewer.
3. Under *Criteria*, create a criteria set, add requirements and publish it.
4. **Supplier:** log out and register a supplier company. Fill in the founding year under *My company* and upload documents under *My documents*.
5. Under *My applications*, apply to the criteria set and submit the application.
6. **Reviewer:** log in with the reviewer account, open the application, then *Start review*, *Run automatic evaluation*, *Download* the documents to check them, judge the manual criteria and *Decide*.
7. The supplier sees the decision and its reasons. The e-mail is in Mailpit: http://localhost:8025.

Admin account: `admin@localready.local` / `localready-admin-demo` (for the demo only; see [Configuration](#configuration)).

### Demo data (normal profile)

With the application running, one command fills it with two buyers and their reviewers, three suppliers, their documents and applications (needs Node 24):

```bash
node scripts/seed-demo.mjs
```

Every demo account has the password `localready-demo-2026`:

| Role | Company | E-mail | State after the script |
|---|---|---|---|
| Buyer | Anadolu Makina | `buyer@anadolu.example` | *Welding subcontractor qualification* is published |
| Reviewer | Anadolu Makina | `reviewer@anadolu.example` | One application waits for review |
| Buyer | Marmara Otomotiv | `buyer@marmara.example` | *Painting subcontractor qualification* is published |
| Reviewer | Marmara Otomotiv | `reviewer@marmara.example` | No applications yet, so a supplier can apply live |
| Supplier | Yıldız Kaynak Atölyesi | `info@yildiz.example` | Applied to Anadolu Makina, submitted; ISO 45001 is missing |
| Supplier | Demir Metal San. | `info@demir.example` | Not qualified at Anadolu Makina: ISO 45001 has expired |
| Supplier | Cam Boya Ltd. | `info@cam.example` | Not qualified at Anadolu Makina: ISO 9001 ends too soon, too little experience |

The admin account is the one under [First steps](#first-steps). The script uses the REST API and adds only what is missing. For demos only: never run it on a real installation, because the password is public.

### Demo data (dev profile)

The `dev` profile skips registration: it loads demo companies and a criteria set, and a *Demo user* menu switches between roles. Never use it outside development, because anyone can act as any user.

```bash
SPRING_PROFILES_ACTIVE=dev docker compose up --build            # Linux, macOS, Git Bash
```

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"; docker compose up --build   # Windows PowerShell
```

To go back, clear the variable (`Remove-Item Env:SPRING_PROFILES_ACTIVE` in PowerShell) and start again.

## Configuration

Docker Compose reads these from a `.env` file. Copy [`.env.example`](.env.example) to `.env` and edit it; never commit `.env`.

| Variable | Default | Meaning |
|---|---|---|
| `DB_USER`, `DB_PASSWORD` | `localready` | Database account, set when the database is first created |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | `admin@localready.local`, `localready-admin-demo` | First admin, created only if there is no admin yet |
| `JWT_SECRET` | a development value | Signs the login tokens; at least 32 characters. Set your own outside development. Changing it logs everyone out |
| `SPRING_PROFILES_ACTIVE` | empty | `dev` loads the demo data |

A backend started without Docker Compose also reads:

| Variable | Default | Meaning |
|---|---|---|
| `JWT_EXPIRATION_MINUTES` | `60` | How long a login lasts |
| `EXPIRY_CHECK_CRON` | `0 0 6 * * *` | When the daily document expiry check runs; `-` turns it off |
| `STORAGE_ROOT` | `./data/uploads` | Where uploaded files are stored |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM` | `localhost`, `1025`, `no-reply@localready.local` | Mail server and sender |

It creates no admin account unless `ADMIN_PASSWORD` is set.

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

On Windows use `.\mvnw.cmd` instead of `./mvnw`.

## Troubleshooting

| Problem | Fix |
|---|---|
| `failed to connect to the docker API` | Docker Desktop is not running. Start it and wait until it is ready |
| `port is already allocated` | Another program uses 3000, 5432, 8025, 1025 or 8080. Stop it, or a second copy of this project |
| `JAVA_HOME` is not set, or "release version 21 not supported" | Install JDK 21, set `JAVA_HOME` to it and open a new terminal |
| `Could not find a valid Docker environment` in the tests | The integration tests need Docker Desktop running |
| A changed `DB_PASSWORD` or `ADMIN_PASSWORD` has no effect, or the backend cannot connect to the database | The old values are already stored in the database. `docker compose down -v` starts over and **deletes all data** |
| The backend stops at startup with `ADMIN_PASSWORD must have 15 to 72 characters` | Your `.env` still has the old demo password (`admin12345`). Since PR #46 a password needs at least 15 characters: change `ADMIN_PASSWORD` in `.env` (for example to `localready-admin-demo`) or delete the line. Only a new database creates the admin, so this shows up after `docker compose down -v` |
| The *Demo user* menu is missing | The backend is not running with the `dev` profile |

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
