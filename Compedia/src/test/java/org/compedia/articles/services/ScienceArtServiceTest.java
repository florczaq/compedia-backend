package org.compedia.articles.services;

import org.compedia.articles.entities.ScientificArticle;
import org.compedia.articles.repositories.ScienceArtRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.compedia.articles.services.fixture.ArticleHtmlFixtureService;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;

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

    private final ArticleHtmlFixtureService htmlFixtureService = new ArticleHtmlFixtureService();

    private ScienceArtService service;

    @BeforeEach
    void setUp() {
        service = new ScienceArtService(API_URL, scienceArtRepository);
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
            "<p>Microstructural coatings enable large heat fluxes to be exchanged during nucleate boiling at small temperature differences. Such heat exchangers are highly efficient and can be used in various mechanical systems. The production techniques of selected types of microstructures (meshes, micro-fins, and longitudinal fins) are presented in the paper, with the main focus on the comparison of thermal performance of these heat-enhancing coatings during nucleate boiling of distilled water and ethyl alcohol. The comparison was done for the same structure height of ca. 0.90. The results indicate that generally, the highest performance was obtained with the laser–processed surface. The heat flux was even about 2.4 times higher for this type of structure than for the micro-fin surface. A modification to the selected model of boiling heat transfer on microstructural coatings was proposed and verified against the experimental data.</p>",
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
}

