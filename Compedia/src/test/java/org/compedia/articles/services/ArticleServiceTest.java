package org.compedia.articles.services;

import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.article.ArticleNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArticleServiceTest {
    
    @Mock
    private ArticleRepository articleRepository;
    
    @Mock
    private ArticleRatingRepository ratingRepository;
    
    @InjectMocks
    private ArticleService articleService;
    
    public ArticleServiceTest () {
        MockitoAnnotations.openMocks(this);
    }
    
    @DisplayName("Should return all articles when repository provides them")
    @Test
    void getAllArticlesReturnsAllArticles () {
        List<Article> mockArticles = List.of(new Article(), new Article());
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        List<Article> result = articleService.getAllArticles();
        
        assertEquals(mockArticles, result);
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("Should return article rating when article exists")
    @Test
    void getRatingForArticleReturnsRatingForExistingArticle () throws ArticleNotFoundException {
        String articleId = "123";
        when(articleRepository.existsArticleById(articleId)).thenReturn(true);
        when(ratingRepository.countByArticleIdAndRating(articleId, true)).thenReturn(5);
        when(ratingRepository.countByArticleIdAndRating(articleId, false)).thenReturn(2);
        
        ArticleRatingDTO result = articleService.getRatingForArticle(articleId);
        
        assertEquals(5, result.positive());
        assertEquals(2, result.negative());
        verify(articleRepository, times(1)).existsArticleById(articleId);
        verify(ratingRepository, times(1)).countByArticleIdAndRating(articleId, true);
        verify(ratingRepository, times(1)).countByArticleIdAndRating(articleId, false);
    }
    
    @DisplayName("Should throw ArticleNotFoundException when article does not exist")
    @Test
    void getRatingForArticleThrowsExceptionForNonExistingArticle () {
        String articleId = "non-existing";
        when(articleRepository.existsArticleById(articleId)).thenReturn(false);
        
        ArticleNotFoundException exception = assertThrows(
          ArticleNotFoundException.class, () -> articleService.getRatingForArticle(articleId));
        
        assertEquals("Article with id: [non-existing] does not exists.", exception.getMessage());
        verify(articleRepository, times(1)).existsArticleById(articleId);
        verifyNoInteractions(ratingRepository);
    }
}
