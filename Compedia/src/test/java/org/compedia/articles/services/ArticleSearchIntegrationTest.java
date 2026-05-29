package org.compedia.articles.services;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.security.authentication.services.AuthenticationService;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Article Search Integration Tests")
class ArticleSearchIntegrationTest {

    private ElasticsearchOperations elasticsearchOperations;
    private ArticleRepository articleRepository;
    private ArticleRatingRepository ratingRepository;
    private ArticleCacheService articleCacheService;
    private AuthenticationService authenticationService;
    private ScienceArtService scienceArtService;

    private ArticleSearchService articleSearchService;
    private ArticleService articleService;

    @BeforeEach
    void setUp() {
        elasticsearchOperations = mock(ElasticsearchOperations.class);
        articleRepository = mock(ArticleRepository.class);
        ratingRepository = mock(ArticleRatingRepository.class);
        articleCacheService = mock(ArticleCacheService.class);
        authenticationService = mock(AuthenticationService.class);
        scienceArtService = mock(ScienceArtService.class);

        articleSearchService = new ArticleSearchService(elasticsearchOperations, articleRepository);
        articleService = new ArticleService(
            articleRepository, ratingRepository, articleCacheService,
            articleSearchService, authenticationService, scienceArtService
        );
    }

    @DisplayName("Article added via service is indexed and returned by search")
    @Test
    void addArticle_thenSearch_returnsIndexedArticle() throws Exception {
        //given - author and saved article ready
        User author = new User();
        author.setId("user1");
        Article savedArticle = buildArticle("art1", "Elasticsearch Deep Dive", ArticleComplexity.INTERMEDIATE);
        when(authenticationService.getUserByUuid("user1")).thenReturn(author);
        when(articleRepository.existsArticleById(any())).thenReturn(false);
        when(articleRepository.save(any())).thenReturn(savedArticle);

        //when - add article through service (also indexes to ES)
        articleService.addArticle("Elasticsearch Deep Dive", "Content about ES", "user1", "INTERMEDIATE", List.of(), List.of());

        //then - article was indexed in Elasticsearch
        verify(elasticsearchOperations).save(savedArticle);

        //when - search for the indexed article
        SearchHits<Article> searchHits = mockSearchHits(List.of(savedArticle));
        when(elasticsearchOperations.search(any(Query.class), eq(Article.class)))
            .thenReturn(searchHits);
        PagedArticlesDTO result = articleService.getAllArticles("Elasticsearch", 0, 10, null, null, null);

        //then - search returns the article
        assertEquals(1, result.totalElements());
        assertEquals("art1", result.content().get(0).getId());
    }

    @DisplayName("Search with complexity filter returns only articles of that complexity")
    @Test
    void search_withComplexityFilter_returnsOnlyMatchingComplexity() throws Exception {
        //given - ES returns articles of mixed complexity
        Article simple = buildArticle("s1", "Simple Java Intro", ArticleComplexity.SIMPLE);
        Article complex = buildArticle("c1", "Advanced Java Patterns", ArticleComplexity.COMPLEX);
        SearchHits<Article> mixedHits = mockSearchHits(List.of(simple, complex));
        when(elasticsearchOperations.search(any(Query.class), eq(Article.class)))
            .thenReturn(mixedHits);

        //when
        PagedArticlesDTO result = articleService.getAllArticles("java", 0, 10, null, null, "SIMPLE");

        //then - complexity filter applied after ES search
        assertEquals(1, result.totalElements());
        assertEquals("s1", result.content().get(0).getId());
    }

    @DisplayName("Deleted article is removed from Elasticsearch index")
    @Test
    void deleteArticle_removesFromElasticsearchIndex() throws Exception {
        //given
        User author = new User();
        author.setId("owner1");
        Article article = buildArticle("del1", "To Be Deleted", ArticleComplexity.SIMPLE);
        article.setAuthor(author);
        when(articleRepository.findById("del1")).thenReturn(java.util.Optional.of(article));

        //when
        articleService.deleteArticle("del1", "owner1");

        //then
        verify(elasticsearchOperations).delete("del1", Article.class);
        verify(articleRepository).deleteById("del1");
    }

    @DisplayName("Search without term returns cached articles, not Elasticsearch")
    @Test
    void getAllArticles_withoutSearchTerm_doesNotQueryElasticsearch() throws Exception {
        //given
        Article article = buildArticle("c1", "Cached Article", ArticleComplexity.SIMPLE);
        when(articleCacheService.getAllArticles()).thenReturn(List.of(article));

        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, null, null, null);

        //then
        assertEquals(1, result.totalElements());
        verifyNoInteractions(elasticsearchOperations);
    }

    @DisplayName("Startup sync indexes all existing database articles into Elasticsearch")
    @Test
    void syncOnStartup_indexesExistingArticlesFromDatabase() {
        //given - database has pre-existing articles
        List<Article> existingArticles = List.of(
            buildArticle("db1", "Article One", ArticleComplexity.SIMPLE),
            buildArticle("db2", "Article Two", ArticleComplexity.COMPLEX)
        );
        when(articleRepository.findAll()).thenReturn(existingArticles);

        //when
        articleSearchService.syncOnStartup();

        //then - all articles bulk-indexed into ES
        verify(elasticsearchOperations).save(existingArticles);
    }

    private Article buildArticle(String id, String title, ArticleComplexity complexity) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setContent("Content for " + title);
        article.setComplexity(complexity);
        article.setDatePosted(LocalDateTime.now());
        return article;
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