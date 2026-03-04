package org.compedia.articles.resolvers;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.services.ArticleService;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ArticleResolverTest {
    
    @Mock
    private ArticleService service;

    @Mock
    private CommentService commentService;
    
    @Mock
    private CacheManager cacheManager;
    
    @Mock
    private Cache cache;
    
    @InjectMocks
    private ArticleResolver resolver;
    
    @DisplayName("Should return all articles when service provides them")
    @Test
    void articlesReturnsAllArticles () throws IllegalArgumentCustomException {
        // Given
        PagedArticlesDTO mockArticlesDTO = new PagedArticlesDTO(
            List.of(new Article(), new Article()), 0, 10, 2, 1);
        when(service.getAllArticles(0, 10, "id", true)).thenReturn(mockArticlesDTO);
        
        // When
        PagedArticlesDTO result = resolver.articles(0, 10, "id", true);
        
        // Then
        assertEquals(mockArticlesDTO, result);
        assertEquals(2, result.articles().size());
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        verify(service, times(1)).getAllArticles(0, 10, "id", true);
        verifyNoMoreInteractions(service);
    }
    
    @DisplayName("Should return single article by id")
    @Test
    void articleReturnsSingleArticle() throws Exception {
        // Given
        Article mockArticle = new Article();
        mockArticle.setId("test-id");
        when(service.getArticleById("test-id")).thenReturn(mockArticle);
        
        // When
        Article result = resolver.article("test-id");
        
        // Then
        assertEquals(mockArticle, result);
        assertEquals("test-id", result.getId());
        verify(service, times(1)).getArticleById("test-id");
    }
    
    @DisplayName("Should return all complexity values")
    @Test
    void complexitiesReturnsAllValues() {
        // When
        List<ArticleComplexity> result = resolver.complexities();
        
        // Then
        assertNotNull(result);
        assertEquals(ArticleComplexity.values().length, result.size());
        assertTrue(result.contains(ArticleComplexity.SIMPLE));
        assertTrue(result.contains(ArticleComplexity.INTERMEDIATE));
        assertTrue(result.contains(ArticleComplexity.COMPLEX));
        // No service interactions for this method
        verifyNoInteractions(service, commentService);
    }
    
    @DisplayName("Should return rating for article via resolver")
    @Test
    void getRatingReturnsRatingDTO () throws Exception {
        // Given
        Article article = new Article();
        article.setId("ABC123");
        RatingDTO mockRating = new RatingDTO(3, 1);
        when(service.getRatingForArticle(article.getId())).thenReturn(mockRating);
        
        // When
        RatingDTO result = resolver.getRating(article);
        
        // Then
        assertNotNull(result);
        assertEquals(3, result.positive());
        assertEquals(1, result.negative());
        verify(service, times(1)).getRatingForArticle(article.getId());
        verifyNoMoreInteractions(service);
    }
    
    @DisplayName("Should return comments for article")
    @Test
    void getCommentsReturnsPagedComments() throws Exception {
        // Given
        Article article = new Article();
        article.setId("test-id");
        PagedCommentsDTO mockComments = new PagedCommentsDTO(List.of(), 0, 10, 0, 0);
        when(commentService.getCommentsForArticle("test-id", 0, 10, "id", true))
            .thenReturn(mockComments);
        
        // When
        PagedCommentsDTO result = resolver.getComments(article, 0, 10, "id", true);
        
        // Then
        assertEquals(mockComments, result);
        verify(commentService, times(1))
            .getCommentsForArticle("test-id", 0, 10, "id", true);
        verifyNoMoreInteractions(commentService);
    }
    
    @DisplayName("addArticle mutation should delegate to service")
    @Test
    void addArticleDelegatesToArticleService () throws Exception {
        // Given
        String title = "Test Title";
        String content = "Test Content";
        String authorId = "user1";
        int subjectId = 1;
        String complexity = "EASY";
        String expectedId = "NEW-ARTICLE-ID";
        
        when(service.addArticle(title, content, authorId, subjectId, complexity))
            .thenReturn(expectedId);
        
        // When
        String result = resolver.addArticle(title, content, authorId, subjectId, complexity);
        
        // Then
        assertEquals(expectedId, result);
        verify(service, times(1))
            .addArticle(title, content, authorId, subjectId, complexity);
        verifyNoMoreInteractions(service);
    }
    
    @DisplayName("Should delete article and evict cache")
    @Test
    void deleteArticleEvictsCacheAndCallsService() throws Exception {
        // Given
        String articleId = "test-id";
        when(cacheManager.getCache("articles")).thenReturn(cache);
        when(service.deleteArticle(articleId)).thenReturn(true);
        
        // When
        boolean result = resolver.deleteArticle(articleId);
        
        // Then
        assertTrue(result);
        verify(cache, times(1)).evict(articleId);
        verify(service, times(1)).deleteArticle(articleId);
        verifyNoMoreInteractions(service, cache);
    }
    
    @DisplayName("Should rate article")
    @Test
    void rateArticleCallsService() throws Exception {
        // Given
        String articleId = "test-id";
        String userId = "user1";
        boolean positive = true;
        String expectedResponse = "Rating added";
        
        when(service.rateArticle(articleId, userId, positive)).thenReturn(expectedResponse);
        
        // When
        String result = resolver.rateArticle(articleId, userId, positive);
        
        // Then
        assertEquals(expectedResponse, result);
        verify(service, times(1)).rateArticle(articleId, userId, positive);
        verifyNoMoreInteractions(service);
    }
    
    @DisplayName("Should edit article and manage cache")
    @Test
    void editArticleManagesCacheAndCallsService() throws Exception {
        // Given
        String articleId = "test-id";
        String title = "Updated Title";
        String content = "Updated Content";
        String complexity = "MEDIUM";
        
        Article cachedArticle = new Article();
        cachedArticle.setId(articleId);
        Article updatedArticle = new Article();
        updatedArticle.setId(articleId);

        when(cacheManager.getCache("articles")).thenReturn(cache);
        when(cache.get(articleId, Article.class)).thenReturn(cachedArticle);
        when(service.editArticle(articleId, title, content, complexity)).thenReturn(updatedArticle);
        
        // When
        Article result = resolver.editArticle(articleId, title, content, complexity);
        
        // Then
        assertEquals(updatedArticle, result);
        verify(cache, times(1)).get(articleId, Article.class);
        verify(cache, times(1)).evict(articleId);
        verify(cache, times(1)).put(articleId, cachedArticle);
        verify(service, times(1)).editArticle(articleId, title, content, complexity);
    }
    
    @DisplayName("Should handle exceptions when service throws them")
    @Test
    void handlesServiceExceptions() throws IllegalArgumentCustomException {
        // Given
        when(service.getAllArticles(anyInt(), anyInt(), anyString(), anyBoolean()))
            .thenThrow(new IllegalArgumentCustomException("Invalid arguments"));
        
        // When & Then
        assertThrows(IllegalArgumentCustomException.class,
            () -> resolver.articles(0, 10, "id", true));
        
        verify(service, times(1)).getAllArticles(0, 10, "id", true);
    }

}
