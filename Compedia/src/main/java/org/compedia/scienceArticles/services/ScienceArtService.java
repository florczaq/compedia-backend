package org.compedia.scienceArticles.services;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.scienceArticles.dto.Edge;
import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.repositories.ScienceArtRepository;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Looks up scientific articles by DOI (Crossref first, DataCite as a fallback) and builds
 * citation graphs from the references Crossref returns with each paper.
 */
@Slf4j
@Service
public class ScienceArtService {
    private static final String SCIENCE_ART_METADATA_CACHE = "scienceArtMetadataCache";
    private static final Pattern DOI_PATTERN = Pattern.compile("^10\\.\\d{4,9}/\\S+$");

    private static final String SCIENCE_ART_GRAPH_CACHE = "scienceArtGraphCache";

    static final int MAX_GRAPH_LEVEL = 4;
    static final int MAX_GRAPH_NODES = 300;
    private static final int LOOKUP_THREADS = 3;
    private static final long MIN_REQUEST_INTERVAL_NANOS = Duration.ofMillis(100).toNanos();
    private static final int MAX_ATTEMPTS = 4;
    private static final long INITIAL_BACKOFF_MS = 500;
    private static final Duration NOT_FOUND_TTL = Duration.ofHours(1);
    private static final int MAX_NOT_FOUND_ENTRIES = 5_000;

    private final RestTemplate restTemplate;
    private final String doiUrl;
    private final String crossrefUrl;
    private final String dataciteUrl;
    private final String userAgent;
    private final String contactEmail;
    private final ScienceArtRepository scienceArtRepository;
    private final CacheManager cacheManager;

    /** DOIs that Crossref and DataCite both reported as unknown, with the time they were found missing. */
    private final Map<String, Instant> notFound = new ConcurrentHashMap<>();
    /** Graph builds in progress, so a reload or a second tab reuses the running one. */
    private final Map<String, CompletableFuture<ScientificArticlesGraph>> graphsInFlight = new ConcurrentHashMap<>();
    private final ExecutorService lookupPool = Executors.newFixedThreadPool(LOOKUP_THREADS, runnable -> {
        Thread thread = new Thread(runnable, "doi-lookup");
        thread.setDaemon(true);
        return thread;
    });

    @Autowired
    public ScienceArtService(
        @Value("${external.api.doi:https://doi.org}") String doiUrl,
        @Value("${external.api.crossref:https://api.crossref.org}") String crossrefUrl,
        @Value("${external.api.datacite:https://api.datacite.org}") String dataciteUrl,
        @Value("${external.api.contact-email:noreply@compedia.pl}") String contactEmail,
        @Value("${external.api.timeout-ms:10000}") long timeoutMs,
        ScienceArtRepository scienceArtRepository,
        CacheManager cacheManager
    ) {
        this.doiUrl = stripTrailingSlash(doiUrl);
        this.crossrefUrl = stripTrailingSlash(crossrefUrl);
        this.dataciteUrl = stripTrailingSlash(dataciteUrl);
        this.contactEmail = contactEmail;
        this.userAgent = "Compedia/1.0 (mailto:" + contactEmail + ")"; // Crossref "polite pool"
        this.restTemplate = new RestTemplateBuilder()
            .connectTimeout(Duration.ofMillis(timeoutMs))
            .readTimeout(Duration.ofMillis(timeoutMs))
            .build();
        this.scienceArtRepository = scienceArtRepository;
        this.cacheManager = cacheManager;
    }

    @PreDestroy
    void shutdown() {
        lookupPool.shutdownNow();
    }

    /**
     * Returns the metadata of a paper, from the cache, the database or the external APIs.
     *
     * @throws IllegalArgumentCustomException if the DOI is malformed or doesn't exist
     * @throws DoiLookupUnavailableException  if the external services couldn't be reached (retry later)
     */
    public ScientificArticle getDOIMetadata(String rawDoi) throws IllegalArgumentCustomException {
        String doi = normalizeDoi(rawDoi);

        ScientificArticle cached = getScientificArticleFromCache(doi);
        if (cached != null && isResolved(cached)) {
            return cached;
        }

        ScientificArticle fromDatabase = scienceArtRepository.findWithReferencesByDoi(doi).orElse(null);
        if (fromDatabase != null && isResolved(fromDatabase)) {
            putScientificArticleInCache(doi, fromDatabase);
            return fromDatabase;
        }

        Instant missingSince = notFound.get(doi);
        if (missingSince != null) {
            if (missingSince.plus(NOT_FOUND_TTL).isAfter(Instant.now())) {
                throw new IllegalArgumentCustomException("DOI not found: " + doi, "DOI_NOT_FOUND");
            }
            notFound.remove(doi);
        }

        ScientificArticle fetched = fetchScientificArticle(doi);
        persist(fetched);
        putScientificArticleInCache(doi, fetched);
        return fetched;
    }

    /**
     * Builds a directed graph of articles and their references, breadth first, up to {@code level}
     * levels (0 = only the root). The level and the number of papers are capped, each level is
     * fetched in parallel, and a build for the same DOI and level that is already running is reused.
     * Papers whose metadata can't be fetched are returned as nodes whose title is their DOI.
     */
    public ScientificArticlesGraph getScientificArticlesGraph(String rawDoi, int level) {
        final String doi;
        try {
            doi = normalizeDoi(rawDoi);
        } catch (IllegalArgumentCustomException e) {
            return new ScientificArticlesGraph(List.of(), List.of());
        }
        int cappedLevel = Math.max(0, Math.min(level, MAX_GRAPH_LEVEL));
        String key = doi + "|" + cappedLevel;

        ScientificArticlesGraph cachedGraph = getGraphFromCache(key);
        if (cachedGraph != null) {
            return cachedGraph;
        }

        CompletableFuture<ScientificArticlesGraph> mine = new CompletableFuture<>();
        CompletableFuture<ScientificArticlesGraph> running = graphsInFlight.putIfAbsent(key, mine);
        if (running != null) {
            return running.join();
        }
        try {
            ScientificArticlesGraph graph = buildGraph(doi, cappedLevel);
            putGraphInCache(key, graph);
            mine.complete(graph);
            return graph;
        } catch (RuntimeException e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            graphsInFlight.remove(key, mine);
        }
    }

    private ScientificArticlesGraph buildGraph(String rootDoi, int level) {
        Map<String, ScientificArticle> nodes = new LinkedHashMap<>();
        Set<Edge> edges = new LinkedHashSet<>();
        Set<String> seen = new LinkedHashSet<>();

        List<String> frontier = List.of(rootDoi);
        seen.add(rootDoi);

        for (int depth = 0; depth <= level && !frontier.isEmpty(); depth++) {
            List<CompletableFuture<ScientificArticle>> lookups = frontier.stream()
                .map(doi -> CompletableFuture.supplyAsync(() -> lookupOrPlaceholder(doi), lookupPool))
                .toList();

            List<String> next = new ArrayList<>();
            for (CompletableFuture<ScientificArticle> lookup : lookups) {
                ScientificArticle article = lookup.join();
                nodes.put(article.getDoi(), article);

                if (depth == level || article.getReferences() == null) continue;
                for (ScientificArticle ref : article.getReferences()) {
                    String refDoi = ref.getDoi();
                    if (seen.contains(refDoi)) {
                        edges.add(new Edge(article.getDoi(), refDoi));
                    } else if (seen.size() < MAX_GRAPH_NODES) {
                        seen.add(refDoi);
                        next.add(refDoi);
                        edges.add(new Edge(article.getDoi(), refDoi));
                    }
                }
            }
            frontier = next;
        }

        return new ScientificArticlesGraph(List.copyOf(nodes.values()), List.copyOf(edges));
    }

    private ScientificArticle lookupOrPlaceholder(String doi) {
        try {
            return getDOIMetadata(doi);
        } catch (IllegalArgumentCustomException | DoiLookupUnavailableException e) {
            log.debug("No metadata for DOI {}: {}", doi, e.getMessage());
            return placeholder(doi);
        }
    }

    /** A node for a paper we know nothing about; its title is its DOI. */
    private ScientificArticle placeholder(String doi) {
        return new ScientificArticle()
            .setDoi(doi)
            .setTitle(doi)
            .setDescription("")
            .setAuthors(new ArrayList<>())
            .setUrl(doiUrl + "/" + doi)
            .setReferences(new ArrayList<>());
    }

    // ---- DOI handling -------------------------------------------------------------------------

    /**
     * Lower-cases a DOI and strips URL prefixes, a {@code doi:} prefix, leading slashes and trailing
     * punctuation (keeping a closing bracket that has its opening one).
     */
    public static String normalizeDoi(String raw) throws IllegalArgumentCustomException {
        if (raw == null) throw new IllegalArgumentCustomException("DOI cannot be empty.", "DOI_INVALID");
        String doi = raw.trim()
            .replaceFirst("(?i)^(https?://)?(dx\\.)?(freedoi\\.org|doi\\.org)/+", "")
            .replaceFirst("(?i)^doi:\\s*", "")
            .replaceAll("^/+", "");

        boolean trimmed = true;
        while (trimmed && !doi.isEmpty()) {
            char last = doi.charAt(doi.length() - 1);
            trimmed = true;
            if (".,;:/]".indexOf(last) >= 0 && !(last == ']' && balanced(doi, '[', ']'))) {
                doi = doi.substring(0, doi.length() - 1);
            } else if (last == ')' && !balanced(doi, '(', ')')) {
                doi = doi.substring(0, doi.length() - 1);
            } else {
                trimmed = false;
            }
        }

        doi = doi.toLowerCase(Locale.ROOT);
        if (!DOI_PATTERN.matcher(doi).matches()) {
            throw new IllegalArgumentCustomException("Invalid DOI: " + raw, "DOI_INVALID");
        }
        return doi;
    }

    private static boolean balanced(String text, char open, char close) {
        return text.chars().filter(c -> c == open).count() >= text.chars().filter(c -> c == close).count();
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /** Rows without a title are stubs created for a reference whose metadata hasn't been fetched yet. */
    private boolean isResolved(ScientificArticle article) {
        return article.getTitle() != null
               && !article.getTitle().isBlank()
               && !article.getTitle().equalsIgnoreCase(article.getDoi());
    }

    // ---- External APIs ------------------------------------------------------------------------

    private ScientificArticle fetchScientificArticle(String doi) throws IllegalArgumentCustomException {
        boolean unavailable = false;

        try {
            Optional<JsonNode> crossref = getJson(crossrefUrl + "/works/" + encodePath(doi)
                                                  + "?mailto=" + UriUtils.encodeQueryParam(contactEmail, StandardCharsets.UTF_8));
            if (crossref.isPresent()) {
                return parseCrossref(doi, crossref.get().path("message"));
            }
        } catch (RestClientException e) {
            log.warn("Crossref lookup failed for {}: {}", doi, e.getMessage());
            unavailable = true;
        }

        try {
            Optional<JsonNode> datacite = getJson(dataciteUrl + "/dois/" + encodePath(doi));
            if (datacite.isPresent()) {
                return parseDatacite(doi, datacite.get().path("data").path("attributes"));
            }
        } catch (RestClientException e) {
            log.warn("DataCite lookup failed for {}: {}", doi, e.getMessage());
            unavailable = true;
        }

        if (unavailable) {
            // Don't remember this as "doesn't exist": the services may just be down
            throw new DoiLookupUnavailableException("Could not reach the DOI services for " + doi + ", try again later");
        }
        if (notFound.size() >= MAX_NOT_FOUND_ENTRIES) notFound.clear();
        notFound.put(doi, Instant.now());
        throw new IllegalArgumentCustomException("DOI not found: " + doi, "DOI_NOT_FOUND");
    }

    private Optional<JsonNode> getJson(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.USER_AGENT, userAgent);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        long backoffMs = INITIAL_BACKOFF_MS;
        for (int attempt = 1; ; attempt++) {
            awaitRequestSlot();
            try {
                JsonNode body = restTemplate
                    .exchange(URI.create(url), HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class)
                    .getBody();
                return Optional.ofNullable(body);
            } catch (HttpClientErrorException.NotFound e) {
                return Optional.empty();
            } catch (HttpClientErrorException.TooManyRequests e) {
                if (attempt >= MAX_ATTEMPTS) throw e;
                log.debug("429 from {}, retrying in {} ms", url, backoffMs);
                sleep(backoffMs + ThreadLocalRandom.current().nextLong(backoffMs / 2 + 1));
                backoffMs *= 2;
            }
        }
    }

    private final Object requestSlotLock = new Object();
    private long nextRequestAtNanos = System.nanoTime();

    private void awaitRequestSlot() {
        long waitNanos;
        synchronized (requestSlotLock) {
            long now = System.nanoTime();
            long slot = Math.max(now, nextRequestAtNanos);
            nextRequestAtNanos = slot + MIN_REQUEST_INTERVAL_NANOS;
            waitNanos = slot - now;
        }
        if (waitNanos > 0) sleep(waitNanos / 1_000_000, (int) (waitNanos % 1_000_000));
    }

    private static void sleep(long millis) {
        sleep(millis, 0);
    }

    private static void sleep(long millis, int nanos) {
        try {
            Thread.sleep(millis, nanos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DoiLookupUnavailableException("Interrupted while waiting for the DOI services");
        }
    }

    private static String encodePath(String doi) {
        return UriUtils.encodePath(doi, StandardCharsets.UTF_8);
    }

    private ScientificArticle parseCrossref(String doi, JsonNode message) throws IllegalArgumentCustomException {
        String title = message.path("title").path(0).asText("").trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentCustomException("DOI has no title in Crossref: " + doi, "DOI_NO_TITLE");
        }

        List<String> authors = new ArrayList<>();
        for (JsonNode author : message.path("author")) {
            String name = (author.path("given").asText("") + " " + author.path("family").asText("")).trim();
            if (name.isEmpty()) name = author.path("name").asText("").trim();
            if (!name.isEmpty()) authors.add(name);
        }

        List<String> referenceDois = new ArrayList<>();
        for (JsonNode reference : message.path("reference")) {
            referenceDois.add(reference.path("DOI").asText(null));
        }

        return buildArticle(doi, title, stripTags(message.path("abstract").asText("")), authors, referenceDois);
    }

    private ScientificArticle parseDatacite(String doi, JsonNode attributes) throws IllegalArgumentCustomException {
        String title = attributes.path("titles").path(0).path("title").asText("").trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentCustomException("DOI has no title in DataCite: " + doi, "DOI_NO_TITLE");
        }

        List<String> authors = new ArrayList<>();
        for (JsonNode creator : attributes.path("creators")) {
            String name = creator.path("name").asText("").trim();
            if (!name.isEmpty()) authors.add(name);
        }

        List<String> referenceDois = new ArrayList<>();
        for (JsonNode related : attributes.path("relatedIdentifiers")) {
            if ("Cites".equals(related.path("relationType").asText())
                && "DOI".equals(related.path("relatedIdentifierType").asText())) {
                referenceDois.add(related.path("relatedIdentifier").asText(null));
            }
        }

        String description = stripTags(attributes.path("descriptions").path(0).path("description").asText(""));
        return buildArticle(doi, title, description, authors, referenceDois);
    }

    private ScientificArticle buildArticle(
        String doi, String title, String description, List<String> authors, List<String> referenceDois
    ) {
        Set<String> uniqueReferences = new LinkedHashSet<>();
        for (String raw : referenceDois) {
            if (raw == null) continue; // references without a DOI can't be followed
            try {
                String reference = normalizeDoi(raw);
                if (!reference.equals(doi)) uniqueReferences.add(reference);
            } catch (IllegalArgumentCustomException ignored) {
                // malformed reference DOI
            }
        }

        List<ScientificArticle> references = new ArrayList<>();
        for (String referenceDoi : uniqueReferences) {
            references.add(scienceArtRepository.findById(referenceDoi)
                .orElseGet(() -> new ScientificArticle().setDoi(referenceDoi).setTitle("").setDescription("")));
        }

        return new ScientificArticle()
            .setDoi(doi)
            .setTitle(title)
            .setDescription(description)
            .setAuthors(authors)
            .setUrl(doiUrl + "/" + doi)
            .setReferences(references);
    }

    private static String stripTags(String markup) {
        return markup.isBlank() ? "" : Jsoup.parse(markup).text();
    }

    // ---- Persistence and cache ----------------------------------------------------------------

    private void persist(ScientificArticle article) {
        try {
            // Referenced papers we haven't resolved are stored as stubs (no title) so the join rows have a target
            for (ScientificArticle reference : article.getReferences()) {
                if (!scienceArtRepository.existsById(reference.getDoi())) {
                    scienceArtRepository.save(reference);
                }
            }
            scienceArtRepository.save(article);
        } catch (DataIntegrityViolationException e) {
            // Another request stored the same paper at the same time
            log.debug("Concurrent insert for DOI {}: {}", article.getDoi(), e.getMessage());
        }
    }

    private ScientificArticlesGraph getGraphFromCache(String key) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_GRAPH_CACHE);
        return cache == null ? null : cache.get(key, ScientificArticlesGraph.class);
    }

    private void putGraphInCache(String key, ScientificArticlesGraph graph) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_GRAPH_CACHE);
        if (cache != null) {
            cache.put(key, graph);
        }
    }

    private ScientificArticle getScientificArticleFromCache(String doi) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_METADATA_CACHE);
        return cache == null ? null : cache.get(doi, ScientificArticle.class);
    }

    private void putScientificArticleInCache(String doi, ScientificArticle article) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_METADATA_CACHE);
        if (cache != null) {
            cache.put(doi, article);
        }
    }
}
