package org.compedia.articles.resolvers;

import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.resolvers.ScienceArtResolver;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScienceArtResolverTest {

    @Mock
    private ScienceArtService scienceArtService;

    @InjectMocks
    private ScienceArtResolver resolver;

    @DisplayName("Should return DOI metadata from the service")
    @Test
    void scienceArticleMetadataReturnsMetadataFromService() throws IllegalArgumentCustomException {
        ScientificArticle metadata = new ScientificArticle()
            .setDoi("10.1000/example")
            .setTitle("Sample title")
            .setDescription("Sample abstract")
            .setAuthors(List.of("Alice", "Bob"))
            .setUrl("SomeUrl");

        when(scienceArtService.getDOIMetadata("10.1000/example")).thenReturn(metadata);

        ScientificArticle result = resolver.scienceArticleMetadata("10.1000/example");

        assertEquals(metadata, result);
        verify(scienceArtService, times(1)).getDOIMetadata("10.1000/example");
        verifyNoMoreInteractions(scienceArtService);
    }

    @DisplayName("Should pass null DOI to the service without altering it")
    @Test
    void doiMetadataDelegatesNullScienceArticleToService() throws IllegalArgumentCustomException {
        ScientificArticle metadata = new ScientificArticle()
            .setDoi(null)
            .setTitle("Title")
            .setDescription("Description")
            .setAuthors(List.of())
            .setUrl("SomeUrl");
        when(scienceArtService.getDOIMetadata(null)).thenReturn(metadata);

        ScientificArticle result = resolver.scienceArticleMetadata(null);

        assertEquals(metadata, result);
        verify(scienceArtService, times(1)).getDOIMetadata(null);
        verifyNoMoreInteractions(scienceArtService);
    }

    @DisplayName("Should propagate service exceptions")
    @Test
    void scienceArticleMetadataPropagatesServiceException() throws IllegalArgumentCustomException {
        when(scienceArtService.getDOIMetadata("invalid-doi"))
            .thenThrow(new IllegalArgumentCustomException("Failed to fetch DOI metadata for DOI: invalid-doi"));

        assertThrows(
            IllegalArgumentCustomException.class,
            () -> resolver.scienceArticleMetadata("invalid-doi")
        );

        verify(scienceArtService, times(1)).getDOIMetadata("invalid-doi");
        verifyNoMoreInteractions(scienceArtService);
    }
}
