package org.compedia.articles.resolvers;

import org.compedia.articles.entities.Article;
import org.compedia.articles.services.ArticleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
