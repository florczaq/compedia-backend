# Architecture

Compedia is a single Spring Boot 3.4 / Java 21 application (Maven, base package `org.compedia`) that exposes GraphQL,
a few REST endpoints and a STOMP WebSocket, backed by PostgreSQL. Optional helper services (Ollama, GROBID) are called
over HTTP.

```
 Browser / frontend ──┬── GraphQL  POST /graphql
                      ├── REST     /auth/**, /api/v1/articles/**
                      └── STOMP    /api/chat  (SockJS or plain WebSocket)
                              │
                     ┌────────▼─────────┐        ┌───────────┐
                     │  Compedia server │───────▶│ PostgreSQL│
                     └─┬──────┬───────┬─┘        └───────────┘
                       │      │       └──▶ Crossref / DataCite / doi.org  (DOI metadata)
                       │      └──────────▶ Ollama   (tags, scanned-PDF OCR)
                       └─────────────────▶ GROBID   (PDF → TEI XML)
```

## Packages

Each feature has its own package, usually split into `entities`, `repositories`, `services`, `resolvers`
(GraphQL) or `controllers` (REST), and `dto` / `mappers`.

| Package          | Responsibility                                                                                        |
|------------------|-------------------------------------------------------------------------------------------------------|
| `articles`       | Articles, ratings, tags (`ArticleTagService`), search, PDF import (`PdfArticleImportService`, GROBID/Ollama clients, async jobs) |
| `comments`       | Threaded comments and their ratings                                                                   |
| `assets`         | Image upload/download (`AssetsController`), asset metadata linked to articles, cleanup job            |
| `scienceArticles`| DOI metadata and citation graphs from Crossref / DataCite                                             |
| `chat`           | STOMP chat (`MessageController`), message history, session ids (`ChatSessionId`)                      |
| `users`          | Users, roles, search, email-change / password-reset action requests                                   |
| `follows`        | User → user follows; publishes `ArticlePublishedEvent`                                                |
| `tags`           | Followed tags and the feed of their recent articles                                                   |
| `notifications`  | `NEW_ARTICLE` notifications for followers of an author                                                |
| `email`          | SMTP mails (`EmailService`, `MailMessages`)                                                           |
| `security`       | JWT auth (`authentication`), security filter chain (`config`), STOMP auth (`websocket`)               |
| `global`         | Rate limiters, WebSocket and GraphQL scalar configuration, root/error controller                      |
| `common`         | LRU cache, validators, ID generator, exception types and GraphQL exception resolver, async executors  |

GraphQL schema: `src/main/resources/graphql/schema.graphqls`. Resolvers are `@Controller` classes with
`@QueryMapping` / `@MutationMapping` / `@SchemaMapping`.

## Request flow & security

1. `RateLimiterREST` (all non-GraphQL HTTP requests) → 2. `JwtAuthenticationFilter` → 3. controller/resolver.

* Stateless: no sessions, CSRF disabled, CORS from `cors.allowed-origins`.
* Public: `/auth/login|register|refresh|logout`, `/graphql`, `GET /api/v1/articles/assets/**`, `/api/chat/**`
  (handshake only). Everything else needs `Authorization: Bearer <access token>`.
* `/graphql` is permitted at HTTP level; authorisation is decided per resolver (`@PreAuthorize`, user id from the
  token), so queries like `articles` work anonymously and return `myVote: null`.
* Access tokens (15 min) and refresh tokens (1 h) are JWTs with a `role` claim. Refresh tokens are stored in
  `security.refresh_tokens`, so logout invalidates them server-side.
* New accounts are `USER` with `emailVerified = false` and get a confirmation link (24 h). Confirming it gives the role
  from the email domain (`Role.fromEmail`): `@student.pk.edu.pl` → `STUDENT`, `@pk.edu.pl` → `PROFESSOR`, otherwise
  `USER`. `ADMIN` is never derived automatically. Unconfirmed accounts keep working as `USER` and can ask for a new
  link with `resendConfirmationEmail`.
* Passwords are hashed with the configured `PasswordEncoder`.
* Errors: `ExceptionResolver` maps exceptions to GraphQL errors with `extensions.httpStatus` and `extensions.errorCode`
  (for example `TAGS_UNAVAILABLE`, `DOI_SERVICE_UNAVAILABLE`); unknown REST paths return JSON `{status, error}`.

### Rate limiting

Two independent limiters share `ClientBuckets` (Bucket4j token buckets): `RateLimiterREST` (GET vs POST) and
`RateLimiterGraphQL` (queries vs mutations, a `WebGraphQlInterceptor` that parses the document; one operation per
request). See [CONFIGURATION.md](./CONFIGURATION.md#rate-limiting).

## Chat

* Endpoint `/api/chat`; the handshake is open, authentication happens in the STOMP `CONNECT` frame
  (`StompAuthenticationInterceptor` validates the bearer token and only allows subscriptions to `/user/queue/**`).
* A session id is the two user ids sorted and joined with `_` (`ChatSessionId`), so every pair of users has exactly one
  conversation. Only participants can read history or send.
* Messages are persisted in `chat_schema.chat_messages` and pushed to both participants on `/user/queue/messages`;
  refusals go to `/user/queue/errors`. The in-memory simple broker is used (single instance only).

## PDF import

`POST /api/v1/articles/pdf-import` returns `202` with a job id; the work runs on the `pdfImportExecutor` pool.

1. `PdfImportJobService` registers the job (rejects when `pdf.import.job.max-active` is reached) and hands it to
   `PdfImportProcessor`.
2. Embedded images are extracted with PDFBox and later registered as article assets.
3. **GROBID path** (default): the PDF goes to `/api/processFulltextDocument`; `TeiMarkdownConverter` turns the TEI XML
   into Markdown, `FigureImageMatcher` places extracted images at their figures, `RunningTextRemover` strips repeated
   headers/footers. Retries on HTTP 503. If GROBID is disabled, unreachable or yields under 200 characters, step 4 runs.
4. **Fallback**: the PDF text layer is converted to Markdown; pages without enough text (scans) are rendered to images
   and described by the Ollama vision model through `OllamaRequestQueue`.
5. The article is created through `ArticleService.addArticle` (so followers are notified) and the job becomes `DONE`
   with the `articleId`, or `FAILED` with an error message.

Job state is kept in memory: it is lost on restart and finished jobs are dropped after `pdf.import.job.max-age-minutes`.
Only the submitter can poll a job.

## Tags

* Tags are stored on the article. `generateArticleTags(articleId)` (author only) asks Ollama for 3–4 lowercase English
  tags: first the field of study, then sub-topics. The prompt includes the most used existing tags so they are reused;
  `TagNormalizer` cleans the answer and enforces `article.tags.max` / `max-new`.
* `tags(limit)` returns tags with usage counts; `articles(tag: …)` filters by tag; `search` also matches tags with
  typo/plural tolerance (`TagSearchMatcher`).
* Users can follow tags (`followTag`); `followedTagsFeed` lists recent articles carrying any followed tag.

## Follows & notifications

`ArticleService.addArticle` publishes `ArticlePublishedEvent`. `NotificationEventListener` handles it asynchronously
after the transaction commits (`notificationExecutor`) and `NotificationService` creates a `NEW_ARTICLE` notification
for every follower of the author. A failure there never affects the article. Users read them with `notifications`,
`unreadNotificationCount`, `markNotificationRead`, `markAllNotificationsRead`.

## Scientific references

`ScienceArtService` resolves a DOI through doi.org, Crossref and DataCite (`external.api.*`), returns title, authors,
abstract and the references of the paper, and builds a citation graph up to a given `level`. Results are cached. When
the upstream APIs fail the resolver returns `DOI_SERVICE_UNAVAILABLE` (503).

## Caching

`CacheConfig` registers in-process LRU caches (`common.cache`): `all_articles`, `article`, `comments`, `assets`,
`scienceArtMetadataCache`, `scienceArtGraphCache`. Expired entries are evicted by `EvictionScheduler`
(`cache.eviction.interval`). Caches are per instance and not shared.

## Scheduled jobs

| Job                           | Schedule              | What it does                                                     |
|-------------------------------|-----------------------|------------------------------------------------------------------|
| `EvictionScheduler`           | every 30 min (config) | Evicts expired cache entries                                     |
| `EvictExpiredRefreshTokens`   | hourly                | Deletes expired refresh tokens                                   |
| `PdfJobCleanupScheduler`      | hourly (config)       | Forgets finished PDF import jobs older than the max age          |
| `ExpiredNotificationDeletion` | daily 03:00 UTC       | Deletes notifications older than 30 days                         |
| `ExpiredUserActionDeletion`   | 1st of month 00:00    | Deletes expired email-change / password-reset requests           |
| `ClearUnusedAssetsScheduler`  | 1st of month 00:00    | Deletes asset files that have no metadata row                    |

## Data model

Schemas: `articles_schema` (articles, comments, ratings, assets, users, follows, followed tags, notifications),
`chat_schema` (messages) and `security` (refresh tokens). Article ids are short generated strings
(`IdGenerator`), user ids are UUIDs. Deleting an article cascades to its comments, ratings, assets and notifications.
The schema is created by Hibernate (`ddl-auto=update`); see [DOCKER.md](./DOCKER.md#database).
