package org.compedia.articles.services;

import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.repositories.ScienceArtRepository;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.compedia.articles.services.fixture.ArticleHtmlFixtureService;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScienceArtServiceTest {

    private static final String API_URL = "http://localhost/doi";

    @Mock
    private RestTemplate restTemplate;

    @Mock
    ScienceArtRepository scienceArtRepository;

    @Mock
    CacheManager cacheManager;

    private final ArticleHtmlFixtureService htmlFixtureService = new ArticleHtmlFixtureService();

    private ScienceArtService service;

    @BeforeEach
    void setUp() {
        service = new ScienceArtService(API_URL, scienceArtRepository, cacheManager);
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
    }

    @DisplayName("Should parse DOI metadata from article HTML page")
    @Test
    void getDOIMetadataParsesMetadataFromHtmlPage() throws IllegalArgumentCustomException {
        //given
        String doi = "10.30657/pea.2025.31.37";
        String html = htmlFixtureService.loadArticleHtml();
        when(restTemplate.getForEntity(API_URL + "/" + doi, String.class))
            .thenReturn(new ResponseEntity<>(html, HttpStatus.OK));

        //when
        ScientificArticle result = service.getDOIMetadata(doi);

        //then
        assertEquals(doi, result.getDoi());
        assertEquals("Comparative analysis of boiling heat transfer on surfaces modified with thermal and mechanical techniques", result.getTitle());
        assertEquals(
            List.of("Łukasz J. Orman", "Norbert Radek", "Stanislav Honus", "Jacek Pietraszek"),
            result.getAuthors()
        );
        assertEquals(
            "Microstructural coatings enable large heat fluxes to be exchanged during nucleate boiling at small temperature differences. Such heat exchangers are highly efficient and can be used in various mechanical systems. The production techniques of selected types of microstructures (meshes, micro-fins, and longitudinal fins) are presented in the paper, with the main focus on the comparison of thermal performance of these heat-enhancing coatings during nucleate boiling of distilled water and ethyl alcohol. The comparison was done for the same structure height of ca. 0.90. The results indicate that generally, the highest performance was obtained with the laser–processed surface. The heat flux was even about 2.4 times higher for this type of structure than for the micro-fin surface. A modification to the selected model of boiling heat transfer on microstructural coatings was proposed and verified against the experimental data.",
            result.getDescription()
        );
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + doi, String.class);
        verifyNoMoreInteractions(restTemplate);
    }

    @DisplayName("Should throw when DOI response body is missing")
    @Test
    void getDOIMetadataThrowsWhenResponseBodyIsNull() {
        //given
        String doi = "10.30657/pea.2025.31.37";
        when(restTemplate.getForEntity(API_URL + "/" + doi, String.class))
            .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

        //when
        IllegalArgumentCustomException exception = assertThrows(
            IllegalArgumentCustomException.class,
            () -> service.getDOIMetadata(doi)
        );

        //then
        assertEquals("Failed to fetch metadata for DOI: " + doi, exception.getMessage());
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + doi, String.class);
        verifyNoMoreInteractions(restTemplate);
    }

    @DisplayName("Should throw when DOI response is not successful")
    @Test
    void getDOIMetadataThrowsWhenResponseStatusIsNotSuccessful() {
        //given
        String doi = "10.30657/pea.2025.31.37";
        when(restTemplate.getForEntity(API_URL + "/" + doi, String.class))
            .thenReturn(new ResponseEntity<>("", HttpStatus.INTERNAL_SERVER_ERROR));

        //when
        IllegalArgumentCustomException exception = assertThrows(
            IllegalArgumentCustomException.class,
            () -> service.getDOIMetadata(doi)
        );

        //then
        assertEquals("Failed to fetch metadata for DOI: " + doi, exception.getMessage());
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + doi, String.class);
        verifyNoMoreInteractions(restTemplate);
    }

    @DisplayName("Should retrieve scientific articles graph with 2-level deep traversal")
    @Test
    void getScientificArticlesGraphRetrievesTwoLevelDeepGraph() {
        // given
        String mainDoi = "10.1111/main";
        String refB = "10.2222/ref-b";
        String refC = "10.3333/ref-c";
        String refD = "10.4444/ref-d";
        String refE = "10.5555/ref-e";
        String refF = "10.6666/ref-f";

        // References are not stored yet, so graph traversal should fetch them from API.
        when(scienceArtRepository.findById(refB)).thenReturn(Optional.empty());
        when(scienceArtRepository.findById(refC)).thenReturn(Optional.empty());
        when(scienceArtRepository.findById(refD)).thenReturn(Optional.empty());
        when(scienceArtRepository.findById(refE)).thenReturn(Optional.empty());
        when(scienceArtRepository.findById(refF)).thenReturn(Optional.empty());
        when(scienceArtRepository.findById(mainDoi)).thenReturn(Optional.empty());

        // Mock RestTemplate responses with references
        String mainHtml = createMockHtmlWithReferences(mainDoi, "Main Article", List.of(refB, refC));
        String htmlB = createMockHtmlWithReferences(refB, "Article B", List.of(refD, refE));
        String htmlC = createMockHtmlWithReferences(refC, "Article C", List.of(refF));
        String htmlD = createMockHtmlWithReferences(refD, "Article D", List.of());
        String htmlE = createMockHtmlWithReferences(refE, "Article E", List.of());
        String htmlF = createMockHtmlWithReferences(refF, "Article F", List.of());

        when(restTemplate.getForEntity(API_URL + "/" + mainDoi, String.class))
            .thenReturn(new ResponseEntity<>(mainHtml, HttpStatus.OK));
        when(restTemplate.getForEntity(API_URL + "/" + refB, String.class))
            .thenReturn(new ResponseEntity<>(htmlB, HttpStatus.OK));
        when(restTemplate.getForEntity(API_URL + "/" + refC, String.class))
            .thenReturn(new ResponseEntity<>(htmlC, HttpStatus.OK));
        when(restTemplate.getForEntity(API_URL + "/" + refD, String.class))
            .thenReturn(new ResponseEntity<>(htmlD, HttpStatus.OK));
        when(restTemplate.getForEntity(API_URL + "/" + refE, String.class))
            .thenReturn(new ResponseEntity<>(htmlE, HttpStatus.OK));
        when(restTemplate.getForEntity(API_URL + "/" + refF, String.class))
            .thenReturn(new ResponseEntity<>(htmlF, HttpStatus.OK));

        // when
        ScientificArticlesGraph graph = service.getScientificArticlesGraph(mainDoi, 2);

        // Debug: Print nodes and edges
        System.out.println("\n=== Graph Traversal Results ===");
        System.out.println("Nodes (" + graph.nodes().size() + "):");
        graph.nodes().forEach(node -> System.out.println("  - " + node.getDoi() + ": " + node.getTitle()));
        System.out.println("Edges (" + graph.edges().size() + "):");
        graph.edges().forEach(edge -> System.out.println("  - " + edge.first() + " -> " + edge.second()));
        System.out.println("============================\n");

        // then
        // Verify all 6 nodes are present
        assertEquals(6, graph.nodes().size());
        assertEquals(List.of(mainDoi, refB, refC, refD, refE, refF),
            graph.nodes().stream().map(ScientificArticle::getDoi).toList());

        // Verify all edges are present (5 edges: main->B, main->C, B->D, B->E, C->F)
        assertEquals(5, graph.edges().size());
        List<String> edgeStrings = graph.edges().stream()
            .map(edge -> edge.first() + " -> " + edge.second())
            .toList();
        List<String> expectedEdges = List.of(
            mainDoi + " -> " + refB,
            mainDoi + " -> " + refC,
            refB + " -> " + refD,
            refB + " -> " + refE,
            refC + " -> " + refF
        );
        assertEquals(expectedEdges.stream().sorted().toList(), edgeStrings.stream().sorted().toList());

        // Verify RestTemplate was called exactly once per DOI
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + mainDoi, String.class);
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + refB, String.class);
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + refC, String.class);
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + refD, String.class);
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + refE, String.class);
        verify(restTemplate, times(1)).getForEntity(API_URL + "/" + refF, String.class);
    }

    /**
     * Helper method to create mock HTML with citation_reference meta tags
     */
    private String createMockHtmlWithReferences(String doi, String title, List<String> referenceDois) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head>");
        html.append("<meta charset='utf-8'>");
        html.append("<meta name='citation_doi' content='").append(doi).append("'>");
        html.append("<meta name='citation_title' content='").append(title).append("'>");
        html.append("<meta name='citation_author' content='Test Author'>");
        html.append("<meta name='citation_abstract' content='Test abstract'>");

        // Add reference meta tags
        for (String refDoi : referenceDois) {
            html.append("<meta name='citation_reference' content='Reference to https://doi.org/")
                .append(refDoi).append("'/>");
        }

        html.append("</head><body></body></html>");
        return html.toString();
    }
}
