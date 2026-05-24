package org.compedia.global.rateLimiter;

import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.TokenLimitExceededException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimiterGraphQLTest {

    @Mock
    private WebGraphQlRequest request;

    @Mock
    private WebGraphQlInterceptor.Chain chain;

    @Mock
    private WebGraphQlResponse response;

    // Ensure every @Test method in this class contains the exact section markers:
    //given
    //when
    //then

    @DisplayName("intercept allows query request when query token is available")
    @Test
    void interceptAllowsQueryRequestWhenQueryTokenIsAvailable() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(request.getDocument()).thenReturn("query GetArticles { articles { content { id } } }");
        when(chain.next(request)).thenReturn(Mono.just(response));
        //when
        WebGraphQlResponse result = interceptor.intercept(request, chain).block();
        //then
        assertSame(response, result);
        verify(chain, times(1)).next(request);
    }

    @DisplayName("intercept allows mutation request when mutation token is available")
    @Test
    void interceptAllowsMutationRequestWhenMutationTokenIsAvailable() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(request.getDocument()).thenReturn("mutation AddArticle { deleteArticle(id: \"ABC123\") }");
        when(chain.next(request)).thenReturn(Mono.just(response));
        //when
        WebGraphQlResponse result = interceptor.intercept(request, chain).block();
        //then
        assertSame(response, result);
        verify(chain, times(1)).next(request);
    }

    @DisplayName("intercept returns token limit exceeded when query limit is exhausted")
    @Test
    void interceptReturnsTokenLimitExceededWhenQueryLimitIsExhausted() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 10, 60_000);
        when(request.getDocument()).thenReturn("query GetArticles { articles { content { id } } }");
        when(chain.next(request)).thenReturn(Mono.just(response));
        //when
        assertNotNull(interceptor.intercept(request, chain).block());
        Throwable thrown = assertThrows(Throwable.class, () -> interceptor.intercept(request, chain).block());
        //then
        assertExceptionType(thrown, TokenLimitExceededException.class);
        verify(chain, times(1)).next(request);
    }

    @DisplayName("intercept returns token limit exceeded when mutation limit is exhausted")
    @Test
    void interceptReturnsTokenLimitExceededWhenMutationLimitIsExhausted() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(10, 1, 60_000);
        when(request.getDocument()).thenReturn("mutation RemoveArticle { deleteArticle(id: \"ABC123\") }");
        when(chain.next(request)).thenReturn(Mono.just(response));
        //when
        assertNotNull(interceptor.intercept(request, chain).block());
        Throwable thrown = assertThrows(Throwable.class, () -> interceptor.intercept(request, chain).block());
        //then
        assertExceptionType(thrown, TokenLimitExceededException.class);
        verify(chain, times(1)).next(request);
    }

    @DisplayName("intercept keeps query and mutation limits independent")
    @Test
    void interceptKeepsQueryAndMutationLimitsIndependent() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(chain.next(request)).thenReturn(Mono.just(response));
        //when
        when(request.getDocument()).thenReturn("query GetArticles { articles { content { id } } }");
        assertNotNull(interceptor.intercept(request, chain).block());

        when(request.getDocument()).thenReturn("mutation RemoveArticle { deleteArticle(id: \"ABC123\") }");
        assertNotNull(interceptor.intercept(request, chain).block());
        //then
        verify(chain, times(2)).next(request);
    }

    @DisplayName("intercept returns bad request when document has no operations")
    @Test
    void interceptReturnsBadRequestWhenDocumentHasNoOperations() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(request.getDocument()).thenReturn("fragment ArticleFields on Article { id title }");
        //when
        Throwable thrown = assertThrows(Throwable.class, () -> interceptor.intercept(request, chain).block());
        //then
        IllegalArgumentCustomException exception = assertExceptionType(thrown, IllegalArgumentCustomException.class);
        assertTrue(exception.getMessage().contains("No operations found"));
        verify(chain, never()).next(request);
    }

    @DisplayName("intercept returns bad request when document has multiple operations")
    @Test
    void interceptReturnsBadRequestWhenDocumentHasMultipleOperations() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(request.getDocument()).thenReturn("query First { complexities } query Second { complexities }");
        //when
        Throwable thrown = assertThrows(Throwable.class, () -> interceptor.intercept(request, chain).block());
        //then
        IllegalArgumentCustomException exception = assertExceptionType(thrown, IllegalArgumentCustomException.class);
        assertTrue(exception.getMessage().contains("Multiple operations"));
        verify(chain, never()).next(request);
    }

    @DisplayName("intercept returns bad request when document syntax is invalid")
    @Test
    void interceptReturnsBadRequestWhenDocumentSyntaxIsInvalid() {
        //given
        RateLimiterGraphQL interceptor = new RateLimiterGraphQL(1, 1, 60_000);
        when(request.getDocument()).thenReturn("query Broken { articles(");
        //when
        Throwable thrown = assertThrows(Throwable.class, () -> interceptor.intercept(request, chain).block());
        //then
        IllegalArgumentCustomException exception = assertExceptionType(thrown, IllegalArgumentCustomException.class);
        assertSame("Invalid GraphQL syntax", exception.getMessage());
        verify(chain, never()).next(request);
    }

    private <T extends Throwable> T assertExceptionType(Throwable thrown, Class<T> expectedType) {
        Throwable current = thrown;
        
        while (current != null) {
            if (expectedType.isInstance(current)) {
                return expectedType.cast(current);
            }
            current = current.getCause();
        }
        
        throw new AssertionError(
          "Expected exception type in chain: " + expectedType.getSimpleName() + ", but got: " + thrown,
          thrown
        );
    }
}




