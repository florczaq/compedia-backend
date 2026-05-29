package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleSearchServiceTest {

    @Mock
    private ElasticsearchOperations elasticsearchOperations;

    @Mock
    private ArticleRepository articleRepository;

    private ArticleSearchService articleSearchService;

    @BeforeEach
    void setUp() {
        articleSearchService = new ArticleSearchService(elasticsearchOperations, articleRepository);
    }

    @DisplayName("Should execute multi-match query and return mapped results")
    @Test
    void searchByText_executesQueryAndReturnsMappedArticles() {
        //given
        var article = new Article();
        article.setId("abc123");
        article.setTitle("Java Guide");
        SearchHits<Article> searchHits = mockSearchHits(List.of(article));
        when(elasticsearchOperations.search(any(Query.class), eq(Article.class)))
            .thenReturn(searchHits);

        //when
        List<Article> result = articleSearchService.searchByText("java");

        //then
        assertEquals(1, result.size());
        assertEquals("abc123", result.get(0).getId());
        verify(elasticsearchOperations).search(any(Query.class), eq(Article.class));
    }

    @DisplayName("Should return empty list when Elasticsearch returns no hits")
    @Test
    void searchByText_returnsEmptyListWhenNoResults() {
        //given
        SearchHits<Article> emptyHits = mockSearchHits(List.of());
        when(elasticsearchOperations.search(any(Query.class), eq(Article.class)))
            .thenReturn(emptyHits);

        //when
        List<Article> result = articleSearchService.searchByText("nonexistent");

        //then
        assertTrue(result.isEmpty());
    }

    @DisplayName("Should save article to Elasticsearch index")
    @Test
    void index_savesArticleToElasticsearch() {
        //given
        var article = new Article();
        article.setId("abc123");

        //when
        articleSearchService.index(article);

        //then
        verify(elasticsearchOperations).save(article);
    }

    @DisplayName("Should delete article from Elasticsearch by id")
    @Test
    void remove_deletesArticleFromElasticsearchById() {
        //given
        String id = "abc123";

        //when
        articleSearchService.remove(id);

        //then
        verify(elasticsearchOperations).delete(id, Article.class);
    }

    @DisplayName("Should bulk-index all articles from database on startup")
    @Test
    void syncOnStartup_indexesAllArticlesFromRepository() {
        //given
        List<Article> articles = List.of(new Article(), new Article());
        when(articleRepository.findAll()).thenReturn(articles);

        //when
        articleSearchService.syncOnStartup();

        //then
        verify(articleRepository).findAll();
        verify(elasticsearchOperations).save(articles);
    }

    @DisplayName("Should not call Elasticsearch when database is empty on startup")
    @Test
    void syncOnStartup_withEmptyDatabase_savesEmptyCollection() {
        //given
        when(articleRepository.findAll()).thenReturn(List.of());

        //when
        articleSearchService.syncOnStartup();

        //then
        verify(elasticsearchOperations).save(List.of());
    }

    @SuppressWarnings("unchecked")
    private SearchHits<Article> mockSearchHits(List<Article> articles) {
        List<SearchHit<Article>> hitList = articles.stream().map(article -> {
            SearchHit<Article> hit = mock(SearchHit.class);
            when(hit.getContent()).thenReturn(article);
            return hit;
        }).toList();
        SearchHits<Article> hits = mock(SearchHits.class);
        when(hits.stream()).thenReturn(hitList.stream());
        return hits;
    }
}