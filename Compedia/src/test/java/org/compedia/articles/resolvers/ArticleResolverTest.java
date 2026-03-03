package org.compedia.articles.resolvers;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.services.ArticleService;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cache.CacheManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ArticleResolverTest {
    
    @Mock
    private ArticleService service;
    
    @Mock
    private ArticleService articleService;

    @Mock
    private CommentService commentService;
    
    @Mock
    private CacheManager cacheManager;
    
    private final ArticleResolver resolver;
    
    public ArticleResolverTest () {
        MockitoAnnotations.openMocks(this);
        this.resolver = new ArticleResolver(service, commentService, articleService, cacheManager);
    }
    
    @DisplayName("Should return all articles when service provides them")
    @Test
    void articlesReturnsAllArticles () throws IllegalArgumentCustomException {
        PagedArticlesDTO mockArticlesDTO = new PagedArticlesDTO(List.of(new Article(), new Article()), 0, 10, 2, 1);
        when(service.getAllArticles(0, 10, "id", true)).thenReturn(mockArticlesDTO);
        
        PagedArticlesDTO result = resolver.articles(0, 10, "id", true);
        
        assertEquals(mockArticlesDTO, result);
        verify(service, times(1)).getAllArticles(0, 10, "id", true);
    }
    
    @DisplayName("Should return rating for article via resolver")
    @Test
    void getRatingReturnsRatingDTO () throws Exception {
        Article article = new Article();
        article.setId("ABC123");
        
        when(service.getRatingForArticle(article.getId())).thenReturn(new RatingDTO(3, 1));
        
        RatingDTO result = resolver.getRating(article);
        
        assertEquals(3, result.positive());
        assertEquals(1, result.negative());
        verify(service, times(1)).getRatingForArticle(article.getId());
    }
    
    @DisplayName("addArticle mutation should delegate to articleService")
    @Test
    void addArticleDelegatesToArticleService () throws Exception {
        String title = "T";
        String content = "C";
        String authorId = "user1";
        int subjectId = 1;
        String complexity = "EASY";
        
        when(articleService.addArticle(title, content, authorId, subjectId, complexity)).thenReturn("NEWID");
        
        String result = resolver.addArticle(title, content, authorId, subjectId, complexity);
        
        assertEquals("NEWID", result);
        verify(articleService, times(1)).addArticle(title, content, authorId, subjectId, complexity);
    }
}
