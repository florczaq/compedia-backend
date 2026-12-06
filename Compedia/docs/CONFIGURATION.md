# Configuration reference

Properties live in `src/main/resources/application.properties`; the `docker` profile
(`application-docker.properties`) overrides the database and Ollama URLs. Defaults in the "Default" column are the
values in `application.properties` (the in-code fallback is given in brackets when it differs).

Secrets come from environment variables, see [DOCKER.md](./DOCKER.md#environment-env).

## Server & database

| Property                                    | Default                                     | Description                                   |
|---------------------------------------------|---------------------------------------------|-----------------------------------------------|
| `server.port` / `server.address`            | `8080` / `0.0.0.0`                          | Listen port and address                       |
| `spring.datasource.url`                     | `jdbc:postgresql://localhost:5432/${POSTGRES_DB}` | `postgres` host under the `docker` profile |
| `spring.datasource.username` / `password`   | `${POSTGRES_USER}` / `${POSTGRES_PASSWORD}` |                                               |
| `spring.jpa.hibernate.ddl-auto`             | `update`                                    | Hibernate creates / alters tables             |
| `spring.jpa.show-sql`                       | `true` (`false` in `docker`)                | SQL logging                                   |

All timestamps are UTC (`CompediaApplication.TIME_ZONE`).

## Security & CORS

| Property                                  | Default                  | Description                                                              |
|-------------------------------------------|--------------------------|--------------------------------------------------------------------------|
| `security.jwt.secret`                     | `${JWT_SECRET_KEY}`      | HMAC signing key                                                         |
| `security.jwt.access.token.expiration`    | `900000` (15 min)        | Access token lifetime in ms                                              |
| `security.jwt.refresh.token.expiration`   | `3600000` (1 h)          | Refresh token lifetime in ms                                             |
| `cors.allowed-origins`                    | `${frontend.base-url}`   | Comma-separated origins allowed from browsers (not in the properties file; set it when the frontend is served from several origins) |
| `frontend.base-url`                       | `http://localhost:3000`  | Used for CORS and for links in emails                                    |

## Rate limiting

Token buckets per client (per user id when a valid access token is sent, otherwise per IP). GraphQL and REST are
limited separately; WebSocket traffic is not limited.

| Property                              | Default | Description                                  |
|---------------------------------------|---------|----------------------------------------------|
| `ratelimiter.graphql.queries.limit`   | `600`   | GraphQL queries per window (per IP)          |
| `ratelimiter.graphql.mutations.limit` | `120`   | GraphQL mutations per window (per IP)        |
| `ratelimiter.requests.get.limit`      | `600`   | REST `GET` requests per window               |
| `ratelimiter.requests.post.limit`     | `120`   | REST `POST` requests per window              |
| `ratelimiter.timewindow`              | `60000` | Window length in ms                          |

Exceeding a REST limit returns `429 Rate limit exceeded`; GraphQL returns a `TokenLimitExceeded` error.

## Cache & assets

| Property                  | Default     | Description                                                    |
|---------------------------|-------------|----------------------------------------------------------------|
| `cache.eviction.interval` | `1800000`   | How often expired cache entries are evicted, in ms (30 min)    |
| `assets.path`             | `./assets`  | Directory for uploaded images (`/app/assets` in Docker)        |
| `spring.servlet.multipart.max-file-size` / `max-request-size` | `50MB` | Upload limit      |

## PDF import

| Property                                | Default (in code)   | Description                                                               |
|-----------------------------------------|---------------------|---------------------------------------------------------------------------|
| `pdf.import.executor.core-pool-size`    | `2`                 | Import worker threads                                                     |
| `pdf.import.executor.max-pool-size`     | `4`                 |                                                                           |
| `pdf.import.executor.queue-capacity`    | `20`                | Jobs waiting for a worker                                                 |
| `pdf.import.job.max-active`             | `50`                | Pending + processing jobs; more are rejected                              |
| `pdf.import.job.max-age-minutes`        | `60`                | Finished jobs older than this are forgotten                               |
| `pdf.import.job.cleanup.interval`       | `3600000`           | How often finished jobs are evicted, in ms                                |
| `pdf.import.grobid.enabled`             | `true`              | Use GROBID; `false` always uses the text layer                            |
| `pdf.import.grobid.url`                 | `${GROBID_URL:http://localhost:8070}` |                                                         |
| `pdf.import.grobid.timeout-seconds`     | `180`               | Read timeout                                                              |
| `pdf.import.ollama.dpi`                 | `150` (`72`)        | Resolution scanned pages are rendered at                                  |
| `pdf.import.ollama.max-scanned-pages`   | `0` (unlimited)     | Cap on pages sent to the vision model                                     |
| `pdf.import.ollama.max-images`          | `50`                | Cap on embedded images kept as assets                                     |
| `pdf.import.ollama.timeout-seconds`     | `300` (`120`)       | Per-request timeout                                                       |

## Ollama

| Property                | Default                         | Description                                                    |
|-------------------------|---------------------------------|----------------------------------------------------------------|
| `ollama.base-url`       | `http://localhost:11434`        | `http://ollama:11434` under the `docker` profile               |
| `ollama.model`          | `llava:7b-v1.6-mistral-q4_0`    | Must match the model pulled by `ollama-init` in `compose.yaml` |
| `ollama.num-ctx`        | `2048`                          | Context window                                                 |
| `ollama.queue.workers`  | `1`                             | Requests run through one queue so the model is not overloaded  |
| `ollama.queue.capacity` | `100`                           | Waiting requests; a full queue rejects new ones                |
| `ollama.queue.retries`  | `2`                             | Retries on failure or HTTP 429, with exponential back-off      |
| `ollama.queue.backoff-ms` | `2000`                        | First retry delay, doubled each time                           |

## Article tags

| Property                     | Default | Description                                                           |
|------------------------------|---------|-----------------------------------------------------------------------|
| `article.tags.max`           | `4`     | Maximum tags per article                                              |
| `article.tags.max-new`       | `2`     | Maximum tags that do not exist yet                                    |
| `article.tags.vocabulary-size` | `80`  | Most-used existing tags offered to the model for reuse                |
| `article.tags.excerpt-chars` | `1500`  | Part of the article text sent to the model                            |

## Notifications

| Property                                | Default | Description                              |
|-----------------------------------------|---------|------------------------------------------|
| `notifications.executor.core-pool-size` | `2`     | Threads creating notifications           |
| `notifications.executor.max-pool-size`  | `4`     |                                          |
| `notifications.executor.queue-capacity` | `100`   |                                          |

Notifications older than 30 days are deleted nightly (see [ARCHITECTURE.md](./ARCHITECTURE.md#scheduled-jobs)).

## External APIs (DOI lookup)

| Property                    | Default                       | Description                                       |
|-----------------------------|-------------------------------|---------------------------------------------------|
| `external.api.doi`          | `https://doi.org`             | DOI resolver                                      |
| `external.api.crossref`     | `https://api.crossref.org`    | Crossref metadata                                 |
| `external.api.datacite`     | `https://api.datacite.org`    | DataCite metadata                                 |
| `external.api.contact-email`| `${spring.mail.username}`     | Sent to Crossref for its polite pool              |
| `external.api.timeout-ms`   | `10000`                       |                                                   |

## Email & user actions

| Property                          | Default                  | Description                                              |
|-----------------------------------|--------------------------|----------------------------------------------------------|
| `spring.mail.host` / `port`       | `ssl0.ovh.net` / `587`   | SMTP server                                              |
| `spring.mail.username`            | `noreply@compedia.pl`    | Sender address                                           |
| `spring.mail.password`            | `${EMAIL_PASSWORD}`      |                                                          |
| `user.actions.request.ttl`        | `900000` (15 min)        | Lifetime of an email-change / password-reset request     |
| `user.actions.password.urlpath`   | `/password-reset`        | Path appended to `frontend.base-url` in the mail link    |
| `user.actions.email.urlpath`      | `/email-reset`           |                                                          |
| `user.actions.confirm.urlpath`    | `/confirm-email`         | Path of the registration confirmation link               |
| `user.actions.confirm.ttl`        | `86400000` (24 h)        | Lifetime of a registration confirmation link             |

## Tests

`src/test/resources/application-test.properties` runs against in-memory H2 with its own, lower rate limits and a
built-in JWT secret, so tests need no database and no `JWT_SECRET_KEY`.
