package org.compedia.scienceArticles.services;

import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.repositories.ScienceArtRepository;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;

import org.compedia.scienceArticles.dto.Edge;

@Service
@RequiredArgsConstructor
public class ScienceArtService {
    private static final String SCIENCE_ART_METADATA_CACHE = "scienceArtMetadataCache";

    private RestTemplate restTemplate;
    private String apiUrl;
    private final ScienceArtRepository scienceArtRepository;
    private final CacheManager cacheManager;

    @Autowired
    public ScienceArtService(@Value("${external.api.doi}") String apiUrl, ScienceArtRepository scienceArtRepository, CacheManager cacheManager) {
        this.restTemplate = new RestTemplate();
        this.apiUrl = apiUrl;
        this.scienceArtRepository = scienceArtRepository;
        this.cacheManager = cacheManager;
    }

    public ScientificArticle getDOIMetadata(String doi) throws IllegalArgumentCustomException {
        ScientificArticle cachedArticle = getScientificArticleFromCache(doi);
        if (cachedArticle != null) {
            return cachedArticle;
        }

        ScientificArticle articleFromDatabase = getScientificArticleFromDatabase(doi);
        if (articleFromDatabase != null) {
            putScientificArticleInCache(doi, articleFromDatabase);
            return articleFromDatabase;
        }

        ScientificArticle fetchedArticle = fetchScientificArticleFromApi(doi);
        scienceArtRepository.save(fetchedArticle);
        putScientificArticleInCache(doi, fetchedArticle);
        return fetchedArticle;
    }

    /**
     * Builds a directed graph of scientific articles and their references up to a specified depth.
     * Nodes are unique ScientificArticle entities, edges represent reference relationships.
     * Uses BFS to preserve level-order (breadth-first) node ordering and avoid circular references.
     *
     * @param doi   the starting article DOI
     * @param level the maximum depth (0 = only the root article, 1 = root + direct references, etc.)
     * @return a ScientificArticlesGraph containing all discovered articles and reference edges
     */
    public ScientificArticlesGraph getScientificArticlesGraph(String doi, @Min(1) int level) {
        Map<String, ScientificArticle> nodesMap = new LinkedHashMap<>();
        Set<Edge> edgesSet = new LinkedHashSet<>();

        Deque<AbstractMap.SimpleEntry<String, Integer>> queue = new ArrayDeque<>();
        queue.add(new AbstractMap.SimpleEntry<>(doi, 0));

        processQueue(level, nodesMap, edgesSet, queue);

        return new ScientificArticlesGraph(
            List.copyOf(nodesMap.values()),
            List.copyOf(edgesSet)
        );
    }

    private void processQueue(
        int level,
        Map<String, ScientificArticle> nodesMap,
        Set<Edge> edgesSet,
        Deque<AbstractMap.SimpleEntry<String, Integer>> queue
    ) {
        if (queue.isEmpty()) {
            return;
        }

        AbstractMap.SimpleEntry<String, Integer> entry = queue.poll();
        processQueueEntry(entry, level, nodesMap, edgesSet, queue);
        processQueue(level, nodesMap, edgesSet, queue);
    }

    private void processQueueEntry(
        AbstractMap.SimpleEntry<String, Integer> entry,
        int level,
        Map<String, ScientificArticle> nodesMap,
        Set<Edge> edgesSet,
        Deque<AbstractMap.SimpleEntry<String, Integer>> queue
    ) {
        String currentDoi = entry.getKey();
        int currentDepth = entry.getValue();

        if (nodesMap.containsKey(currentDoi)) {
            return;
        }

        ScientificArticle article = tryGetArticle(currentDoi);
        if (article == null) {
            return;
        }

        nodesMap.put(currentDoi, article);

        if (currentDepth < level) {
            enqueueReferences(article, currentDoi, currentDepth, nodesMap, edgesSet, queue);
        }
    }

    private ScientificArticle tryGetArticle(String doi) {
        try {
            return getDOIMetadata(doi);
        } catch (IllegalArgumentCustomException e) {
            return null;
        }
    }

    private void enqueueReferences(
        ScientificArticle article,
        String currentDoi,
        int currentDepth,
        Map<String, ScientificArticle> nodesMap,
        Set<Edge> edgesSet,
        Deque<AbstractMap.SimpleEntry<String, Integer>> queue
    ) {
        List<ScientificArticle> references = article.getReferences();
        if (references == null) {
            return;
        }

        for (ScientificArticle ref : references) {
            String refDoi = ref.getDoi();
            edgesSet.add(new Edge(currentDoi, refDoi));
            if (!nodesMap.containsKey(refDoi)) {
                queue.add(new AbstractMap.SimpleEntry<>(refDoi, currentDepth + 1));
            }
        }
    }


    private ScientificArticle getScientificArticleFromDatabase(String doi) {
        return scienceArtRepository.findById(doi).orElse(null);
    }

    private ScientificArticle getScientificArticleFromCache(String doi) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_METADATA_CACHE);
        if (cache == null) {
            return null;
        }
        return cache.get(doi, ScientificArticle.class);
    }

    private void putScientificArticleInCache(String doi, ScientificArticle article) {
        Cache cache = cacheManager.getCache(SCIENCE_ART_METADATA_CACHE);
        if (cache != null) {
            cache.put(doi, article);
        }
    }

    private ScientificArticle fetchScientificArticleFromApi(String doi) throws IllegalArgumentCustomException {
        String doiUrl = buildDoiUrl(doi);
        ResponseEntity<String> response = restTemplate.getForEntity(doiUrl, String.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalArgumentCustomException("Failed to fetch metadata for DOI: " + doi);
        }

        return parseScientificArticle(doi, doiUrl, response.getBody());
    }

    private ScientificArticle parseScientificArticle(String doi, String doiUrl, String htmlResponse) {
        Document doc = Jsoup.parse(htmlResponse);
        String title = doc.select("meta[name=citation_title]").attr("content");
        String abstractText = Jsoup.parse(doc.select("meta[name=citation_abstract]").attr("content")).text();
        List<String> authors = doc.select("meta[name=citation_author]").eachAttr("content");
        List<ScientificArticle> references = parseReferences(doc);

        return new ScientificArticle()
            .setDoi(doi)
            .setTitle(title)
            .setDescription(abstractText)
            .setAuthors(authors)
            .setUrl(doiUrl)
            .setReferences(references);
    }

    /**
     * Parses citation_reference meta tags from the document and resolves already-known
     * scientific articles by DOI from the local database. For unknown DOIs, returns a
     * stub article with only the DOI set so the graph traversal can fetch full details later.
     * DOIs are extracted from the {@code https://doi.org/} URL pattern present in reference content.
     */
    private List<ScientificArticle> parseReferences(Document doc) {
        final String DOI_URL_PREFIX = "https://doi.org/";
        return doc.select("meta[name=citation_reference]").stream()
            .map(el -> el.attr("content"))
            .filter(ref -> ref.contains(DOI_URL_PREFIX))
            .map(ref -> {
                String doi = ref.substring(ref.indexOf(DOI_URL_PREFIX) + DOI_URL_PREFIX.length()).trim().split("[\\s\"'<>]")[0].trim();
                ScientificArticle fromDb = getScientificArticleFromDatabase(doi);
                return fromDb != null ? fromDb : new ScientificArticle().setDoi(doi);
            })
            .filter(article -> article.getDoi() != null && !article.getDoi().isBlank())
            .toList();
    }

    private String buildDoiUrl(String doi) {
        return apiUrl + "/" + doi;
    }


}
