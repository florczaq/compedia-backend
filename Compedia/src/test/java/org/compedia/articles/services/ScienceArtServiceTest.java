package org.compedia.articles.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.scienceArticles.dto.Edge;
import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.repositories.ScienceArtRepository;
import org.compedia.scienceArticles.services.DoiLookupUnavailableException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScienceArtServiceTest {

    private static final String CROSSREF = "http://crossref.test";
    private static final String DATACITE = "http://datacite.test";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private RestTemplate restTemplate;

    @Mock
    ScienceArtRepository scienceArtRepository;

    @Mock
    CacheManager cacheManager;

    private ScienceArtService service;

    @BeforeEach
    void setUp() {
        service = new ScienceArtService(
            "https://doi.org", CROSSREF, DATACITE, "test@example.org", 1000, scienceArtRepository, cacheManager);
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
    }

    private void respond(String baseUrl, String path, String json) throws Exception {
        JsonNode body = MAPPER.readTree(json);
        when(restTemplate.exchange(
            argThat((URI uri) -> uri != null && uri.toString().startsWith(baseUrl + path)),
            eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)
        )).thenReturn(ResponseEntity.ok(body));
    }

    private void fail(String baseUrl, String path, RuntimeException error) {
        when(restTemplate.exchange(
            argThat((URI uri) -> uri != null && uri.toString().startsWith(baseUrl + path)),
            eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)
        )).thenThrow(error);
    }

    private static HttpClientErrorException notFound() {
        return HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null);
    }

    private static String crossrefWork(String title, String... referenceDois) {
        // a reference without a DOI is always included and must be skipped
        String references = java.util.stream.Stream.concat(
                java.util.Arrays.stream(referenceDois).map(doi -> "{\"DOI\":\"" + doi + "\"}"),
                java.util.stream.Stream.of("{\"unstructured\":\"no doi here\"}"))
            .collect(Collectors.joining(","));
        return "{\"message\":{\"title\":[\"" + title + "\"],"
               + "\"author\":[{\"given\":\"Ada\",\"family\":\"Lovelace\"}],"
               + "\"abstract\":\"<jats:p>An <jats:italic>abstract</jats:italic>.</jats:p>\","
               + "\"reference\":[" + references + "]}}";
    }

    @DisplayName("Should read title, authors, abstract and reference DOIs from Crossref")
    @Test
    void getDOIMetadataParsesCrossrefJson() throws Exception {
        respond(CROSSREF, "/works/10.1111/main", crossrefWork("Main paper", "10.2222/Ref-B", "https://doi.org//10.3333/ref-c,"));

        ScientificArticle result = service.getDOIMetadata("10.1111/main");

        assertEquals("10.1111/main", result.getDoi());
        assertEquals("Main paper", result.getTitle());
        assertEquals(List.of("Ada Lovelace"), result.getAuthors());
        assertEquals("An abstract.", result.getDescription());
        assertEquals("https://doi.org/10.1111/main", result.getUrl());
        assertEquals(
            List.of("10.2222/ref-b", "10.3333/ref-c"),
            result.getReferences().stream().map(ScientificArticle::getDoi).toList()
        );
        verify(scienceArtRepository).save(result);
    }

    @DisplayName("Should fall back to DataCite when Crossref doesn't know the DOI")
    @Test
    void getDOIMetadataFallsBackToDatacite() throws Exception {
        fail(CROSSREF, "/works/10.48550/arxiv.1", notFound());
        respond(DATACITE, "/dois/10.48550/arxiv.1",
            "{\"data\":{\"attributes\":{\"titles\":[{\"title\":\"An arXiv paper\"}],"
            + "\"creators\":[{\"name\":\"Doe, Jane\"}],\"descriptions\":[{\"description\":\"About things\"}]}}}");

        ScientificArticle result = service.getDOIMetadata("doi:10.48550/arXiv.1");

        assertEquals("10.48550/arxiv.1", result.getDoi());
        assertEquals("An arXiv paper", result.getTitle());
        assertEquals(List.of("Doe, Jane"), result.getAuthors());
        assertEquals("About things", result.getDescription());
    }

    @DisplayName("Should report a DOI that no service knows, and remember that")
    @Test
    void getDOIMetadataThrowsAndCachesNegativeResultWhenDoiIsUnknown() {
        fail(CROSSREF, "/works/10.1111/missing", notFound());
        fail(DATACITE, "/dois/10.1111/missing", notFound());

        assertThrows(IllegalArgumentCustomException.class, () -> service.getDOIMetadata("10.1111/missing"));
        assertThrows(IllegalArgumentCustomException.class, () -> service.getDOIMetadata("10.1111/missing"));

        verify(restTemplate, times(2)).exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class));
        verify(scienceArtRepository, never()).save(any());
    }

    @DisplayName("Should tell network errors apart from unknown DOIs and not remember them")
    @Test
    void getDOIMetadataThrowsUnavailableWhenServicesFail() {
        fail(CROSSREF, "/works/10.1111/flaky", new HttpServerErrorException(HttpStatus.BAD_GATEWAY));
        fail(DATACITE, "/dois/10.1111/flaky", new HttpServerErrorException(HttpStatus.BAD_GATEWAY));

        assertThrows(DoiLookupUnavailableException.class, () -> service.getDOIMetadata("10.1111/flaky"));
        assertThrows(DoiLookupUnavailableException.class, () -> service.getDOIMetadata("10.1111/flaky"));

        verify(restTemplate, times(4)).exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class));
    }

    @DisplayName("Should reject malformed DOIs without calling any service")
    @Test
    void getDOIMetadataRejectsMalformedDoi() {
        assertThrows(IllegalArgumentCustomException.class, () -> service.getDOIMetadata("not a doi"));
        assertThrows(IllegalArgumentCustomException.class, () -> service.getDOIMetadata(null));
        verifyNoInteractions(restTemplate);
    }

    @DisplayName("Should normalize DOIs from URLs, prefixes and trailing punctuation")
    @Test
    void normalizeDoiCleansInput() throws IllegalArgumentCustomException {
        assertEquals("10.5194/bg-2016-527", ScienceArtService.normalizeDoi("/10.5194/bg-2016-527,"));
        assertEquals("10.5194/bg-2016-527", ScienceArtService.normalizeDoi("https://doi.org//10.5194/BG-2016-527."));
        assertEquals("10.5194/bg-2016-527", ScienceArtService.normalizeDoi("DOI:10.5194/bg-2016-527"));
        assertEquals("10.1002/(sici)1097-0258(19980815/30)17:15/16<1661::aid-sim968>3.0.co;2-2",
            ScienceArtService.normalizeDoi("10.1002/(SICI)1097-0258(19980815/30)17:15/16<1661::AID-SIM968>3.0.CO;2-2"));
        assertEquals("10.1000/abc(1)", ScienceArtService.normalizeDoi("10.1000/abc(1))"));
    }

    @DisplayName("Should build a two level graph, with unknown papers as placeholder nodes")
    @Test
    void getScientificArticlesGraphRetrievesTwoLevelDeepGraph() throws Exception {
        respond(CROSSREF, "/works/10.1111/main", crossrefWork("Main", "10.2222/b", "10.3333/c"));
        respond(CROSSREF, "/works/10.2222/b", crossrefWork("B", "10.4444/d"));
        fail(CROSSREF, "/works/10.3333/c", notFound());
        fail(DATACITE, "/dois/10.3333/c", notFound());
        respond(CROSSREF, "/works/10.4444/d", crossrefWork("D"));

        ScientificArticlesGraph graph = service.getScientificArticlesGraph("10.1111/main", 2);

        assertEquals(
            Set.of("10.1111/main", "10.2222/b", "10.3333/c", "10.4444/d"),
            graph.nodes().stream().map(ScientificArticle::getDoi).collect(Collectors.toSet())
        );
        assertEquals(
            Set.of(new Edge("10.1111/main", "10.2222/b"), new Edge("10.1111/main", "10.3333/c"),
                new Edge("10.2222/b", "10.4444/d")),
            Set.copyOf(graph.edges())
        );
        ScientificArticle unknown = graph.nodes().stream()
            .filter(n -> n.getDoi().equals("10.3333/c")).findFirst().orElseThrow();
        assertEquals("10.3333/c", unknown.getTitle());
    }

    @DisplayName("Should only walk as many levels as asked")
    @Test
    void getScientificArticlesGraphStopsAtRequestedLevel() throws Exception {
        respond(CROSSREF, "/works/10.1111/main", crossrefWork("Main", "10.2222/b"));
        respond(CROSSREF, "/works/10.2222/b", crossrefWork("B", "10.4444/d"));

        ScientificArticlesGraph graph = service.getScientificArticlesGraph("10.1111/main", 1);

        assertEquals(2, graph.nodes().size());
        assertEquals(List.of(new Edge("10.1111/main", "10.2222/b")), graph.edges());
    }

    @DisplayName("Should not loop on circular references")
    @Test
    void getScientificArticlesGraphHandlesCycles() throws Exception {
        respond(CROSSREF, "/works/10.1111/a", crossrefWork("A", "10.2222/b"));
        respond(CROSSREF, "/works/10.2222/b", crossrefWork("B", "10.1111/a"));

        ScientificArticlesGraph graph = service.getScientificArticlesGraph("10.1111/a", 4);

        assertEquals(2, graph.nodes().size());
        assertEquals(Set.of(new Edge("10.1111/a", "10.2222/b"), new Edge("10.2222/b", "10.1111/a")),
            Set.copyOf(graph.edges()));
    }
}
