# Backend issues and requested changes

## Priority 1 — broken features or security

### 1. Search: Elasticsearch documents can't be read back, and they leak password hashes

- **Symptom:** `articles(search: "…")` always returns an empty list. The backend log shows
  `Elasticsearch search failed …: No converter found capable of converting from type [java.lang.Long] to type [java.time.LocalDateTime]`.
- **Cause:** `articles/entities/Article.java` is both the JPA entity and the Elasticsearch `@Document`.
  `datePosted` (`LocalDateTime`) has no `@Field` mapping, so it's stored as epoch millis (mapping `long`)
  and can't be read back. The whole `author` (`User`) is serialized into the index too, **including the
  email and bcrypt password hash**. Elasticsearch runs with `xpack.security.enabled=false`.
- **Also:** `ArticleSearchService.searchByText` catches every exception and returns `List.of()`, so the
  API can't tell "no results" from "search is broken".
- **Fix (proper):** use a separate `ArticleSearchDocument` (id, title, content, tags, complexity,
  datePosted, authorName). Search it, then load `Article`s from Postgres with `findAllById`, keeping the
  search order.
- **Fix (minimal):**

  ```java
  @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
  private LocalDateTime datePosted;

  @org.springframework.data.annotation.Transient   // excluded from ES, Hibernate still maps it
  @ManyToOne(fetch = FetchType.LAZY) …
  private User author;
  ```

- **After fixing:** delete the existing index (wrong mapping, contains password hashes) and restart the
  backend so it re-syncs on startup (`syncOnStartup`):
  `curl -X DELETE http://localhost:9200/articles && docker compose restart backend` (note: this also wipes the database, see issue 6b).
- **Background:** search used to be a simple in-memory "contains" filter. It became Elasticsearch-only
  in commit `f83c931` (2026-05-29). The old frontend only filtered the 4 articles already on the page,
  which is why search "used to work".

### 2. DOI metadata lookup fails for most publishers

- **Target behaviour:** [backend-citation-graph-spec.md](backend-citation-graph-spec.md).
- **Symptom:** creating a scientific article logs
  `IllegalArgumentCustomException: Failed to fetch metadata for DOI …`. The article is saved **without**
  the reference and the user isn't told. Citation-graph nodes mostly have no metadata.
- **Cause:** `scienceArticles/services/ScienceArtService.java` fetches `https://freedoi.org/<doi>`
  (`external.api.doi`) and scrapes `citation_*` meta tags with Jsoup. freedoi.org now only redirects:
  freedoi → doi.org → the publisher's site.
  - `RestTemplate` (Java `HttpURLConnection`) won't follow an `https`→`http` redirect. This breaks
    IEEE, Springer, ejournals.eu, …
  - Several publishers answer `403` to the `Java/21` user agent: Science, ACM, MDPI.
  - Some chains end on login or link pages without `citation_title`: Nature, Elsevier. These are saved
    with an **empty title**.
  - Measured on 10 well-known DOIs: **2/10 work** (PLOS, arXiv).
- **Second bug:** `parseReferences` keeps trailing punctuation, and leading slashes when the citation
  text has `https://doi.org//10.…`. So `/10.5194/bg-2016-527,` is looked up and gets a 404, the node
  gets that string as its DOI **and title**, and its `url` (`https://freedoi.org//10.…,`) is broken.
  Fix: `doi = doi.replaceAll("^/+", "").replaceAll("[.,;:)\\]/]+$", "");` (keep balanced `)`).
  **Frontend workaround:** `normalizeGraph` in `articleGraphController.ts` cleans node and edge DOIs,
  treats a title equal to the raw DOI as "no metadata", and links nodes to `https://doi.org/<doi>`.
- **Fix:** use structured metadata instead of scraping:
  - `https://doi.org/<doi>` with `Accept: application/vnd.citationstyles.csl+json` covers Crossref
    **and** DataCite (arXiv, Zenodo, …). Or `https://api.crossref.org/works/<doi>`, which returned
    9/10 of the same sample, including reference lists (`reference[].DOI`). Fall back to
    `https://api.datacite.org/dois/<doi>`.
  - Parse JSON: `title[0]`, `author[].given/family`, `abstract` (JATS XML, so strip tags),
    `reference[].DOI` (skip references without a DOI).
  - Set connect/read timeouts (`new RestTemplate()` has none) and send a `User-Agent` with a contact
    e-mail (Crossref's "polite pool").
  - Treat a 404 ("DOI doesn't exist") differently from network errors. Don't silently drop the
    reference.
  - Normalize DOIs: lower-case for comparison, strip `https://doi.org/` and `doi:`, URL-encode in paths.
  - Purge bad cached rows in `ScientificArticle` and the metadata cache (empty titles).
- **Demo DOI that works today:** `10.5194/acp-18-1-2018`. The graph shows the paper plus 21 cited
  papers as "no metadata" nodes. Alternatives: `10.5194/gmd-10-1403-2017`, `10.5194/hess-22-6005-2018`.

### 2c. The HTTP rate limit is global, tiny for POST, and its 429 has no CORS headers

- **Symptom:** in the browser, GraphQL calls fail with "blocked by CORS policy" / `net::ERR_FAILED`
  after a burst of requests. Server-rendered pages can fail at the same time.
- **Cause:** `global/rateLimiter/RateLimiterREST` is a servlet filter with **one bucket for all clients**:
  `ratelimiter.requests.post.limit=20` per minute. Every GraphQL request is a POST, so 20 queries a
  minute in total, including the Next server's. The rejection (`429`, plain text) is written before the
  CORS headers are added, so browsers only see a CORS error. `RateLimiterGraphQL` (100 queries/min)
  sits behind it and is never the one that triggers.
- **Fix:** bucket per client (IP or user), a much higher limit for GraphQL, and add CORS headers to the
  429 (or run the CORS filter first).
- **Frontend workaround:** the citation graph gets missing node metadata from doi.org directly instead
  of `scienceArticleMetadata`.

### 2d. The citation graph takes minutes and can't be cancelled

- **Symptom:** `scienceArticleGraph(level: 2)` for a paper with ~70 references runs for several minutes.
  The log shows the same DOIs walked by two threads at once (a reload or a second tab).
- **Cause:** `ScienceArtService.getScientificArticlesGraph` does a breadth-first walk and fetches each
  DOI's freedoi.org page in sequence. Only successful lookups are cached (`getDOIMetadata`), so every
  failing DOI is scraped again on each request. `new RestTemplate()` has no timeouts. The work isn't tied
  to the HTTP request, so it keeps running after the client disconnects.
- **Target behaviour:** [backend-citation-graph-spec.md](backend-citation-graph-spec.md) (full spec with acceptance checks).
- **Fix:** Crossref JSON (issue 2) gives a paper's references in the same response as its metadata;
  cache negative results for a while; set connect/read timeouts; fetch a level in parallel (bounded);
  cap the number of papers per level; reuse an in-flight build for the same DOI and level.
- **Frontend workaround:** the graph is built in the browser from doi.org/Crossref (ADR-15). The backend
  is only asked for papers Crossref has no references for, and only for level 1.

### 3. A token whose user no longer exists crashes the request (HTTP 403)

- **Symptom:** every GraphQL call fails with 403. The log shows
  `IllegalArgumentException: User with id … not found` thrown from the JWT filter chain.
- **Cause:** `security/authentication/jwt/JwtAuthenticationFilter` calls `loadUserByUsername`, which
  throws for unknown users. Spring turns that into a 403 for the whole request.
- **Fix:** catch it in the filter and continue as anonymous, or return 401.
- **Frontend workaround:** HTTP 401/403 redirects to `/session-expired`, which clears the cookie.

### 4. Refresh tokens are never invalidated, and there's no logout

- `JwtService.validateToken` doesn't check the `active` flag that `deactivateRefreshToken` sets, so
  rotated or "deactivated" refresh tokens stay valid until they expire.
- There's no logout endpoint, so a stolen refresh token can't be revoked. Add `POST /auth/logout`.
- The refresh token travels in the URL (`GET /auth/refresh?t=…`) and ends up in logs. Use `POST` with
  a JSON body.

### 5. Votes can be repeated without limit

- `CommentService.rateComment` saves a new `CommentRating` on every call. There's no uniqueness and
  no unvote.
- **Fix:** add a unique `(user_id, comment_id)` constraint plus upsert/toggle logic, an
  `unrateComment` mutation, and a `myVote: Boolean` field on `Comment` (and `Article`).
- **Frontend workaround:** votes are remembered per user in `localStorage`.

### 6a. Article lists crash after any article is added, edited or deleted

- **Symptom:** `articles(...)` fails with `Could not initialize proxy [User#…] - no session`
  (`INTERNAL_ERROR`) for every list that contains an article by another user. `/articles` and the
  archive show the error page. Restarting fixes it until the next add/edit/delete.
- **Cause:** `ArticleCacheService.getAllArticles` caches `articleRepository.findAll()`. `Article.author` is
  `LAZY`, so the cached entities hold uninitialized `User` proxies that can't load once the session is
  closed. On startup the Elasticsearch sync happens to initialize every author, which hides the bug until
  `evictAllArticles()` runs.
- **Fix:** fetch authors with the list (`@EntityGraph(attributePaths = "author")` on a `findAll` override,
  or `JOIN FETCH`), or cache DTOs instead of entities.

### 6b. Every backend restart deletes all data

- `spring.jpa.hibernate.ddl-auto=create-drop` in both `application.properties` and
  `application-docker.properties` drops and recreates every table on startup. Use `update` (or
  `validate` with Flyway/Liquibase migrations). Until then, **don't restart the backend** if the data
  matters (the restart advice under issue 1 included).

### 6c. A PDF-imported article can't be opened

- **Symptom:** right after a PDF import, `article(id)` fails with `Could not initialize proxy [User#…] - no
session` (`INTERNAL_ERROR`), so the article page and its edit page show the error page. The article list works.
- **Cause:** `ArticleService.addArticle` has `@CachePut(value = "article")`. For a PDF import it runs on the
  `pdf-import-*` async thread, outside any request, so the cached `Article` holds an uninitialized `LAZY`
  `author` proxy. `getArticleById` (`@Cacheable`) returns that entity and GraphQL can't load `author.name`.
  The `article` cache is an LRU of 20 with no expiry, so the entry stays broken until it's evicted.
  Articles created through GraphQL aren't affected because the request's session is still open.
- **Fix:** drop `@CachePut` from `addArticle`, or fetch the author eagerly before returning (e.g.
  `Hibernate.initialize(article.getAuthor())`, or a `JOIN FETCH` query), or cache DTOs instead of entities.
- **Second bug, imports with images can't be edited:** `editArticle` re-indexes the article
  (`articleSearchService.index`). For an article with assets, the Elasticsearch converter recurses through
  the asset ↔ article references until `StackOverflowError`. So editing fails, and because `@CacheEvict`
  only runs after a successful call, the broken cache entry stays.
  Fix: index a DTO (id, title, content, complexity) instead of the entity, or mark the back-references
  `@Transient`/`@JsonIgnore` for the search document.
- **Frontend workarounds:** when the import job is `DONE`, `getPdfImportStatusAction` sends `editArticle`
  with only the article id to evict the entry (works for imports without images). If `article(id)` still
  fails with this error (`isDetachedAuthorError`), the article page queries again without `author`
  (`$withAuthor: false`), so the article shows with "unknown author" and no owner controls.

### 7. Account changes: password change can't start, and would lock the user out

Found 2026-10-07 while building `/profile`. Paths under `users/`.

- **Password request is unreachable:** `UsersResolver.requestUsersPasswordChange(String email)` has no
  `@Argument`, and the schema declares `requestUsersPasswordChange: Boolean` without an `email` argument,
  so `email` is always `null` and `findByEmail(null)` fails. **Fix:** for a signed-in user take the e-mail
  from `Authentication` (`@PreAuthorize("isAuthenticated()")`, like `requestUsersEmailChange`). A separate
  `email: String!` argument is only needed for a "forgot password" flow.
- **The new password is stored unhashed:** `UsersService.changeUsersPassword` calls
  `user.setPassword(password)`, but login checks `passwordEncoder.matches`, so after a change the user
  can never sign in again. **Fix:** `user.setPassword(passwordEncoder.encode(password))`. Fix this
  together with the request bug above, or users get locked out the moment the flow starts working.
- **Expiry isn't enforced:** `applyUserAction` never checks `expirationDate`, so a link works until the
  cleanup cron deletes it. `getActionDetails` has the check inverted (`if (action.notExpired()) throw`),
  so it rejects every valid link.
- **E-mail change trusts the client:** `changeUsersEmail(email, actionId)` writes whatever `email` is
  sent instead of the `newEmail` stored with the request, and it isn't checked for uniqueness. Anyone
  holding the link can set any address, including one that already has an account. **Fix:** use the
  stored `newEmail` and drop the argument (or require it to match), and reject taken addresses.
- `changeUsersName` accepts a blank name; `UnsuccessfulOperationException` ("failed to send e-mail") is
  reported as `FORBIDDEN`.
- **Frontend workaround:** the forms validate names, addresses and passwords (min. 8 characters) before
  calling the backend. The confirmation page asks for the new address again because the backend needs
  it. The password section sends the query without arguments, so it works once the request is fixed;
  until then it shows "couldn't send the link".

## Priority 2 — wrong behaviour

| #   | Issue                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | Where                                                                                       | Fix                                                                                                                                                                                                                                    | Frontend workaround                                                                                                                                         |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 6   | Comments cache key ignores page/size/sort                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | `CommentService.getCommentsForArticle` `@Cacheable(key = "#articleId")`                     | Include all arguments in the key                                                                                                                                                                                                       | Always request `COMMENTS_PAGE_SIZE = 100`; no comment pagination                                                                                            |
| 7   | Requesting `references` in the article **list** fails (Hibernate lazy init, HTTP 500)                                                                                                                                                                                                                                                                                                                                                                                                                           | `Article.references` (LAZY) serialized outside a session                                    | `@EntityGraph`/fetch join, or a DTO                                                                                                                                                                                                    | Lists never request references                                                                                                                              |
| 8   | Malformed article id (e.g. `abc-x`) returns `INTERNAL_ERROR`                                                                                                                                                                                                                                                                                                                                                                                                                                                    | `@ValidArticle` constraint → `ExceptionResolver`                                            | Map `ConstraintViolationException` to `BAD_REQUEST`                                                                                                                                                                                    | `isValidArticleId` check → 404 page                                                                                                                         |
| 9   | Auth/permission failures are reported as `INTERNAL_ERROR`                                                                                                                                                                                                                                                                                                                                                                                                                                                       | `common/exceptions/handlers/ExceptionResolver` catches everything non-custom                | Map `AccessDeniedException`/auth errors to `UNAUTHORIZED`/`FORBIDDEN`                                                                                                                                                                  | HTTP status used instead                                                                                                                                    |
| 10  | Login errors reveal registered e-mails ("User with email … not found", "Invalid password") and both return 400                                                                                                                                                                                                                                                                                                                                                                                                  | `AuthenticationService.login/register`                                                      | 401 with a generic message for login, 409 for "already exists"                                                                                                                                                                         | Status codes mapped to generic Polish/English messages                                                                                                      |
| 12  | `editArticle` can't remove references: `null` and `[]` both mean "unchanged". A DOI whose lookup fails is dropped, so editing with a new, unresolvable DOI **replaces the old reference with nothing**                                                                                                                                                                                                                                                                                                          | `ArticleService.updateArticleFields`                                                        | Treat `[]` as "clear", and fail (or keep the old list) when a lookup fails                                                                                                                                                             | Edit form keeps an article with references scientific, never removes the last one, and sends the list only when it changed                                  |
| 14  | `articles(sortBy:)` can't sort by rating (only id, title, datePosted, complexity)                                                                                                                                                                                                                                                                                                                                                                                                                               | `ArticleService.sortArticles`                                                               | Add `rating` (score) and `ratingCount` sorts, ideally in SQL                                                                                                                                                                           | "Top" and "Most votes" fetch up to 1000 articles and rank them on the Next server (`lib/articleFilters.ts`)                                                 |
| 15  | `rateArticle` saves a new rating on every call, like `rateComment` (issue 5), and there's no `myVote`                                                                                                                                                                                                                                                                                                                                                                                                           | `ArticleService.rateArticle`                                                                | Same as issue 5                                                                                                                                                                                                                        | Article votes share the local vote store (`article:<id>` keys)                                                                                              |
| 13  | `editArticle` silently ignores a blank title or content instead of rejecting it                                                                                                                                                                                                                                                                                                                                                                                                                                 | `ArticleService.updateArticleFields`                                                        | Return `BAD_REQUEST`                                                                                                                                                                                                                   | The action validates both before calling                                                                                                                    |
| 11  | `scienceArticleGraph` traversal is recursive (stack overflow risk), unbounded and makes one external call per node                                                                                                                                                                                                                                                                                                                                                                                              | `ScienceArtService.processQueue`                                                            | Iterative loop, max level (4), node cap. Superseded by the full spec in [backend-citation-graph-spec.md](backend-citation-graph-spec.md) (issue 2d)                                                                                    | Graph built in the browser (ADR-15)                                                                                                                         |
| 16  | PDF import saves the vision model's chatter ("Sure, here is the document page in markdown format:", sometimes a ` ```markdown ` fence) as article content                                                                                                                                                                                                                                                                                                                                                       | `PdfOllamaService.convertPagesToMarkdown` (prompt only asks for "markdown, no explanation") | Strip a leading "here is … markdown" line and code fences from the model output, or use Ollama's `system` prompt plus a lower temperature                                                                                              | `cleanArticleMarkdown` (`lib/articleContent.ts`) removes it when rendering, in card excerpts and in the edit form, so saving an edit cleans the stored text |
| 17  | PDF-import images are linked as `/api/v1/articles/assets/<id>`, a path relative to whichever origin renders the markdown, and the asset endpoint sends no cache headers (each view costs REST GETs from the shared 100/min)                                                                                                                                                                                                                                                                                     | `PdfOllamaService.convertPagesToMarkdown`, `AssetsController.getAsset`                      | Store absolute URLs or document the path; send `Cache-Control: immutable` (ids are random UUIDs)                                                                                                                                       | `articleUrlTransform` rewrites those links to `/api/assets/<id>`, a Next route that proxies the image (PNG/JPEG/GIF only) with a one-year immutable cache   |
| 18  | PDF import output is unreliable: (a) page 1 always goes through the vision model even when the PDF has a text layer, and at 72 DPI `llava:7b` **invents content** (a made-up abstract and "[date]" placeholders on a real paper); (b) other pages are raw PDFBox text, so each page becomes one paragraph with running headers, rotated watermark text and "Page N of M" mixed in; (c) the 10-image limit is used up by tiny decorations (76–424 bytes, named "Red", "Sign"…), so most real figures are dropped | `PdfOllamaService.convertPagesToMarkdown`, `extractEmbeddedImages`                          | Use the text layer when a page has one and the vision model only for scanned pages; keep line breaks as paragraphs and drop lines repeated on most pages; skip images under ~10 KB or ~100 px before counting them; render at ≥150 DPI | None possible after import: the backend writes the article itself. The frontend only removes the model's preamble (issue 16)                                |
| 19  | `POST /api/v1/articles/assets` accepts uploads **without authentication** (`permitAll` on `/api/v1/articles/assets/**` covers every method), checks only the file extension, and answers an oversized file with a 500 (`IllegalArgumentException`)                                                                                                                                                                                                                                                              | `WebSecurityConfig`, `AssetsController.uploadAsset`, `AssetsService.validateFileExtension`  | Permit only `GET` for assets; check the file's magic bytes; return 400/413 for invalid or oversized files                                                                                                                              | `uploadImageAction` always sends the token and checks type, size and magic bytes before uploading                                                           |
| 20  | Uploaded images are never linked to an article by the editor, so deleted or abandoned images stay on disk                                                                                                                                                                                                                                                                                                                                                                                                       | `AssetsService` (no cleanup of unlinked assets)                                             | Link assets on save (once 6c's edit crash is fixed) and delete assets no article references                                                                                                                                            | Linking is skipped on purpose: `uploadAssetMetadata` would make the article impossible to edit (issue 6c)                                                   |

## Priority 3 — hardening

- **User e-mails are public:** `User.email` is readable by anonymous requests through `article.author`
  and `comment.user` (found 2026-10-06). Restrict the field to the user themself (or admins). The frontend
  never requests it.
- **Rate limiter is global**, not per user/IP: `RateLimiterGraphQL` allows 100 queries/min for **all**
  users, and server-side rendering from the Next server counts too. `RateLimiterREST` in front of it is
  stricter still (20 POSTs/min for everyone), see issue 2c.
- **CORS** is `allowedOrigins("*")` (TODO in `WebSecurityConfig`). Restrict it to the frontend origin.
- Duplicate exception classes in `common/exceptions/custom` and `common/exceptions/general`
  (`EntityNotFoundException`, `ForbiddenOperationException`, …).
- `RestTemplate` without timeouts in `ScienceArtService`.

## Feature requests

- **OAuth sign-in** (e.g. Google, GitHub or the university account). The backend has to verify the
  provider identity and issue its own access/refresh tokens, because every GraphQL call is authorized
  with the backend JWT. Suggested shape: `POST /auth/oauth/{provider}` taking the provider token (or
  authorization code) and returning the same `{ accessToken, refreshToken }` as `/auth/login`, creating
  the user on first sign-in and linking by verified e-mail. The frontend then adds next-auth OAuth
  providers and exchanges the provider token in the `jwt` callback; nothing else changes.
- **`myVote` on `Comment` and `Article`** (issue 5), so the browser-local vote memory can go.

## Environment notes (root docker-compose)

See [`local-setup.md`](local-setup.md). The root `Compendia/docker-compose.yml` originally had no
Elasticsearch and no Ollama, and the backend's `docker` profile hard-codes `http://ollama:11434`.
The Spring environment variable for `ollama.base-url` is **`OLLAMA_BASEURL`** (not `OLLAMA_BASE_URL`,
which the backend's own `compose.yaml` uses and which is silently ignored).
