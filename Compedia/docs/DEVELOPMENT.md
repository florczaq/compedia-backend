# Development guide

## Requirements

* JDK 21 (the Maven build targets release 21)
* Docker with Compose (PostgreSQL, Ollama, GROBID)
* The Maven wrapper is included (`./mvnw`)

## Run the application on the host

1. Create `Compedia/.env` as described in [DOCKER.md](./DOCKER.md#environment-env) and export it into your shell (the
   Spring properties read `POSTGRES_*`, `JWT_SECRET_KEY` and `EMAIL_PASSWORD` from the environment):

   ```bash
   set -a; source .env; set +a
   ```

2. Start the dependencies you need:

   ```bash
   docker compose up -d postgres ollama ollama-init grobid
   ```

3. Start the server (default profile → `localhost` hosts):

   ```bash
   ./mvnw spring-boot:run
   ```

   `spring-boot-docker-compose` and devtools are on the runtime classpath, so Spring Boot may also try to start the
   compose services itself when you run from an IDE.

The API is then on `http://localhost:8080`. Uploaded images go to `./assets`.

## Tests

```bash
./mvnw test
```

* Unit and slice tests use JUnit 5, Mockito and `spring-security-test`; integration tests run on in-memory H2 with
  `src/test/resources/application-test.properties`. No external service is needed, with one exception:
  `ResetPasswordFlowTest` sends a real mail and reads `TEST_EMAIL` and `EMAIL_PASSWORD` from `.env` (dotenv-java).
* Surefire runs with `-Xmx1536m` and the Mockito agent (configured in `pom.xml`).
* Test resources: `FoodAndFacts.pdf` (PDF import), `articles.html` and `fixtures/doi-article.html` (DOI parsing).
* Areas covered: article service/caching/tags/search, LRU cache and eviction, PDF import (TEI conversion, figure
  matching, running-text removal, fallbacks), Ollama queue, comments, assets, follows, followed tags, notifications,
  chat and STOMP authentication, rate limiters, roles, auth.

The IntelliJ run configuration `.run/Run Tests.run.xml` runs the same suite.

## GraphQL tooling

* Schema: `src/main/resources/graphql/schema.graphqls`. Changing it requires matching resolver changes and updates to
  [QUERIES.md](./QUERIES.md) / [MUTATIONS.md](./MUTATIONS.md) and the tables in the root `README.md`.
* The `graphqlcodegen-maven-plugin` generates client code from `src/main/resources/graphql-client` (currently empty)
  into `target/generated-sources` during the build.
* `docs/graphql.config.yml` and the root `graphql.config.yml` point IDE GraphQL plugins at the schema.
* GraphiQL is not enabled by default. Set `spring.graphql.graphiql.enabled=true` to get it at `/graphiql` (the welcome
  page at `/` links there). Use Postman or any GraphQL client otherwise.

## Conventions

* Feature packages with `entities / repositories / services / resolvers|controllers / dto`.
* Domain errors extend `CustomException` and are turned into GraphQL errors with an HTTP-like status and error code by
  `ExceptionResolver`.
* All timestamps are UTC; use `CompediaApplication.ZONE_ID` instead of the system zone.
* Page sizes are capped at 100 for lists with paging.
* Long-running or optional work (PDF import, notifications) runs on dedicated executors from `AsyncConfig`.

## Building the image manually

```bash
docker build -t compedia_server:latest .
```
