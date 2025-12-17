package org.compedia.articles.resolvers;

import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.services.ArticleService;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.graphql.execution.ErrorType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArticleResolverTest {
    
    @Mock
    private ArticleService service;
    
    @InjectMocks
    private ArticleResolver resolver;
    
    public ArticleResolverTest () {
        MockitoAnnotations.openMocks(this);
    }
    
    @DisplayName("Should return all articles when service provides them")
    @Test
    void articlesReturnsAllArticles () {
        List<Article> mockArticles = List.of(new Article(), new Article());
        when(service.getAllArticles()).thenReturn(mockArticles);
        
        List<Article> result = resolver.articles();
        
        assertEquals(mockArticles, result);
        verify(service, times(1)).getAllArticles();
    }
    
    @DisplayName("Should return article rating when article exists")
    @Test
    void articleRatingReturnsRatingForExistingArticle () throws ArticleNotFoundException, WrongArticleIdFormat {
        String articleId = "123";
        ArticleRatingDTO mockRating = new ArticleRatingDTO(5, 2);
        when(service.getRatingForArticle(articleId)).thenReturn(mockRating);
        
        ArticleRatingDTO result = resolver.articleRating(articleId);
        
        assertEquals(mockRating, result);
        verify(service, times(1)).getRatingForArticle(articleId);
    }
    
    @DisplayName("Should throw ArticleNotFoundException when article does not exist")
    @Test
    void articleRatingThrowsExceptionForNonExistingArticle ()
      throws ArticleNotFoundException, WrongArticleIdFormat {
        String articleId = "non-existing";
        when(service.getRatingForArticle(articleId)).thenThrow(
          new ArticleNotFoundException("Article not found", ErrorType.NOT_FOUND, 404));
        
        assertThrows(ArticleNotFoundException.class, () -> resolver.articleRating(articleId));
        verify(service, times(1)).getRatingForArticle(articleId);
    }
}
