# Docker & services

`compose.yaml` (in `Compedia/`) starts everything the backend needs. All commands below are run from that directory.

```bash
docker compose up -d --build   # build the server image and start every service
docker compose logs -f server  # follow the application log
docker compose down            # stop (add -v to also delete the database, pgAdmin and Ollama volumes)
```

## Services

| Service       | Container            | Image                           | Host port | Purpose                                                              |
|---------------|----------------------|---------------------------------|-----------|----------------------------------------------------------------------|
| `postgres`    | `compedia_db`        | `postgres:15`                   | 5432      | Application database                                                 |
| `pgadmin`     | `compedia_pgadmin`   | `dpage/pgadmin4`                | 15432     | Web UI for the database                                              |
| `ollama`      | `compedia_ollama`    | `ollama/ollama`                 | 11434     | Runs the LLaVA vision model (PDF import fallback) and generates tags |
| `ollama-init` | `compedia_ollama_init` | `ollama/ollama`               | –         | One-shot job: pulls `llava:7b-v1.6-mistral-q4_0`, then exits         |
| `grobid`      | `compedia_grobid`    | `grobid/grobid:0.8.2-crf`       | 8070      | Extracts structured full text (TEI XML) from PDFs                    |
| `server`      | `compedia_server`    | built from `Dockerfile`         | 8080      | The Compedia Spring Boot application                                 |

### Startup order

`server` waits for `ollama` to be healthy and for `ollama-init` to finish, so the first start is slow while the model
is downloaded. It also starts after `postgres` and `pgadmin` have started (not necessarily healthy). `grobid` has no
dependants: the server does not wait for it and falls back to the PDF text layer when GROBID is not reachable.

### Resource limits

| Service    | CPUs | Memory limit | Notes                                           |
|------------|------|--------------|-------------------------------------------------|
| `postgres` | 1    | 512 MB       |                                                 |
| `pgadmin`  | 1    | 512 MB       |                                                 |
| `ollama`   | 4    | 6 GB         | 4 GB reserved; `OLLAMA_NUM_PARALLEL=1`, `OLLAMA_MAX_LOADED_MODELS=1`, `OLLAMA_KEEP_ALIVE=30s` (model is unloaded after 30 s idle) |
| `grobid`   | 2    | 3 GB         | JVM runs with `-Xmx2g`; `restart: "no"`         |
| `server`   | 2    | 1.5 GB       |                                                 |

Plan for roughly 10 GB of free RAM when everything runs at once. To skip the heavy services, see
[Running without Ollama / GROBID](#running-without-ollama--grobid).

### Volumes

| Volume / mount        | Used by    | Contents                                                      |
|-----------------------|------------|---------------------------------------------------------------|
| `postgres_data`       | `postgres` | Database files                                                |
| `pgadmin_data`        | `pgadmin`  | pgAdmin settings                                              |
| `ollama_data`         | `ollama`   | Downloaded models (survives restarts, so the pull happens once) |
| `./assets` (bind)     | `server`   | Uploaded and PDF-extracted images, mounted at `/app/assets`   |
| `./initdb` (bind, ro) | `postgres` | Scripts run on the first start of an empty database           |

## Environment (`.env`)

Create `Compedia/.env` (it is git-ignored). Compose reads it for variable substitution and passes it to the
containers.

| Variable            | Required | Used by              | Description                                               |
|---------------------|----------|----------------------|-----------------------------------------------------------|
| `POSTGRES_USER`     | ✅        | postgres, server     | Database user                                             |
| `POSTGRES_PASSWORD` | ✅        | postgres, server     | Database password                                         |
| `POSTGRES_DB`       | ✅        | postgres, server     | Database name                                             |
| `PGADMIN_EMAIL`     | ✅        | pgadmin              | pgAdmin login                                             |
| `PGADMIN_PASSWORD`  | ✅        | pgadmin              | pgAdmin password                                          |
| `JWT_SECRET_KEY`    | ✅        | server               | Signing key for access and refresh tokens                 |
| `EMAIL_PASSWORD`    | ✅        | server               | Password of the `noreply@compedia.pl` SMTP account (email change / password reset mails) |
| `TEST_EMAIL`        | tests    | `ResetPasswordFlowTest` | Address that receives the test mail (read with dotenv-java) |

Variables set directly in `compose.yaml` for `server`: `SPRING_PROFILES_ACTIVE=docker`, `POSTGRES_HOST`,
`POSTGRES_PORT`, `OLLAMA_BASE_URL=http://ollama:11434`, `GROBID_URL=http://grobid:8070`.

## Server image

`Dockerfile` is a two-stage build:

1. `maven:3-amazoncorretto-21` runs `mvn clean package -DskipTests`.
2. `amazoncorretto:21` runs the jar with `--spring.profiles.active=docker`, `TZ=UTC`, port 8080.

The `docker` profile (`application-docker.properties`) only overrides what differs from `application.properties`: the
database URL (`postgres` host), the Ollama URL, SQL logging off.

> The Dockerfile copies `.env*` into the image. Do not push the built image to a public registry.

## Database

Hibernate manages the schema (`spring.jpa.hibernate.ddl-auto=update`), so new tables and columns (follows, followed
tags, notifications, …) appear on startup without any migration.

`initdb/init.sql` is a pg_dump-style script of the `articles_schema`, `chat_schema` and `security` tables, kept in sync
with the JPA entities. It is applied once, on the first start of an empty volume; `ddl-auto=update` applies any entity
change made after it. `initdb/servers.json` is a ready-made pgAdmin server definition that is currently not mounted (the
mount is commented out in `compose.yaml`) — in pgAdmin register the server manually with host `postgres`, port `5432`.

To reset the database: `docker compose down -v`.

## Running without Ollama / GROBID

* **GROBID** can be turned off with `pdf.import.grobid.enabled=false`; PDF import then always uses the text layer.
* **Ollama** is required for tag generation (`generateArticleTags`) and for importing scanned PDFs. Everything else
  works without it.

To run the application on the host (IDE or `./mvnw spring-boot:run`) while the dependencies stay in Docker, start only
what you need, e.g. `docker compose up -d postgres ollama grobid`, and see [DEVELOPMENT.md](./DEVELOPMENT.md).

## Troubleshooting

| Symptom                                           | Likely cause / fix                                                                   |
|---------------------------------------------------|--------------------------------------------------------------------------------------|
| `server` is stuck in `Created` on first start     | `ollama-init` is still downloading the model; watch `docker compose logs -f ollama-init` |
| Ollama is killed (exit 137)                       | Not enough RAM for the model; free memory or raise the `ollama` limit                |
| PDF import produces plain text without structure  | GROBID is down or returned too little text — check `docker compose logs grobid`      |
| `Could not generate tags, try again later`        | Ollama is unreachable or returned no usable tags (`TAGS_UNAVAILABLE`)                |
| Changed `.env` but the server ignores it          | The file is copied into the image: `docker compose up -d --build server`             |
| Old schema after pulling new code                 | `ddl-auto=update` never drops columns; use `docker compose down -v` for a clean slate |
