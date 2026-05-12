package org.compedia.articles.resolvers;

import org.compedia.articles.dto.DOIMetadata;
import org.compedia.articles.services.DOIService;
import org.compedia.exception.article.IllegalArgumentCustomException;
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
class DOIResolverTest {

    @Mock
    private DOIService doiService;

    @InjectMocks
    private DOIResolver resolver;

    @DisplayName("Should return DOI metadata from the service")
    @Test
    void doiMetadataReturnsMetadataFromService() throws IllegalArgumentCustomException {
        DOIMetadata metadata = new DOIMetadata(
            "10.1000/example",
            "Sample title",
            List.of("Alice", "Bob"),
            "Sample abstract"
        );
        when(doiService.getDOIMetadata("10.1000/example")).thenReturn(metadata);

        DOIMetadata result = resolver.doiMetadata("10.1000/example");

        assertEquals(metadata, result);
        verify(doiService, times(1)).getDOIMetadata("10.1000/example");
        verifyNoMoreInteractions(doiService);
    }

    @DisplayName("Should pass null DOI to the service without altering it")
    @Test
    void doiMetadataDelegatesNullDoiToService() throws IllegalArgumentCustomException {
        DOIMetadata metadata = new DOIMetadata(null, "Title", List.of(), "Description");
        when(doiService.getDOIMetadata(null)).thenReturn(metadata);

        DOIMetadata result = resolver.doiMetadata(null);

        assertEquals(metadata, result);
        verify(doiService, times(1)).getDOIMetadata(null);
        verifyNoMoreInteractions(doiService);
    }

    @DisplayName("Should propagate service exceptions")
    @Test
    void doiMetadataPropagatesServiceException() throws IllegalArgumentCustomException {
        when(doiService.getDOIMetadata("invalid-doi"))
            .thenThrow(new IllegalArgumentCustomException("Failed to fetch DOI metadata for DOI: invalid-doi"));

        assertThrows(
            IllegalArgumentCustomException.class,
            () -> resolver.doiMetadata("invalid-doi")
        );

        verify(doiService, times(1)).getDOIMetadata("invalid-doi");
        verifyNoMoreInteractions(doiService);
    }
}
