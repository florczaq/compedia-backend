package org.compedia.articles.services;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.cache.ArticleCacheService;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.articles.repositories.SubjectRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.ForbiddenOperationException;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.services.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(ArticleServiceCacheTest.TestCacheConfig.class)
class ArticleServiceCacheTest {
    private static final String REQUESTER_USER_ID = "user123";
    
    @Autowired
    private ArticleRepository articleRepository;
    
    @Autowired
    private ArticleRatingRepository ratingRepository;
    
//    @Autowired
//    private UserRepository userRepository;
    
    @Autowired
    private SubjectRepository subjectRepository;
    
    @Autowired
    private CacheManager cacheManager;
    
    @Autowired
    private ArticleService articleService;
    
    @BeforeEach
    void setUp () {
        reset(articleRepository, ratingRepository, subjectRepository);
        
        Cache allArticlesCache = cacheManager.getCache("all_articles");
        Cache articleCache = cacheManager.getCache("article");
        if (allArticlesCache != null) {
            allArticlesCache.clear();
        }
        if (articleCache != null) {
            articleCache.clear();
        }
    }
    
    @DisplayName("getAllArticles caches result on first call")
    @Test
    void getAllArticlesCachesResultOnFirstCall () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        
        //then
        assertNotNull(result);
        assertEquals(2, result.content().size());
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getAllArticles returns cached result on subsequent calls")
    @Test
    void getAllArticlesReturnsCachedResultOnSubsequentCalls () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        
        //then
        // findAll called once — subsequent calls served from all_articles cache
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getAllArticles with different pages uses the same cached article list")
    @Test
    void getAllArticlesDifferentPagesUsesSameCache () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        articleService.getAllArticles(null, 0, 1, "id", true, null, null);
        articleService.getAllArticles(null, 1, 1, "id", true, null, null);
        
        //then
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getAllArticles with different sizes uses the same cached article list")
    @Test
    void getAllArticlesDifferentSizesUsesSameCache () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        articleService.getAllArticles(null, 0, 20, "id", true, null, null);
        
        //then
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getAllArticles with different sort fields uses the same cached article list")
    @Test
    void getAllArticlesDifferentSortFieldsUsesSameCache () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        articleService.getAllArticles(null, 0, 10, "title", true, null, null);
        
        //then
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getAllArticles with different sort directions uses the same cached article list")
    @Test
    void getAllArticlesDifferentSortDirectionsUsesSameCache () throws IllegalArgumentCustomException {
        //given
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        //when
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        articleService.getAllArticles(null, 0, 10, "id", false, null, null);
        
        //then
        verify(articleRepository, times(1)).findAll();
    }
    
    @DisplayName("getArticleById caches result on first call")
    @Test
    void getArticleByIdCachesResultOnFirstCall () throws EntityNotFoundException {
        //given
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        
        //when
        Article result = articleService.getArticleById("abc123");
        
        //then
        assertNotNull(result);
        assertEquals("abc123", result.getId());
        verify(articleRepository, times(1)).findById("abc123");
    }
    
    @DisplayName("getArticleById returns cached result on subsequent calls")
    @Test
    void getArticleByIdReturnsCachedResultOnSubsequentCalls () throws EntityNotFoundException {
        //given
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        
        //when
        articleService.getArticleById("abc123");
        articleService.getArticleById("abc123");
        articleService.getArticleById("abc123");
        
        //then
        verify(articleRepository, times(1)).findById("abc123");
    }
    
    @DisplayName("getArticleById creates separate cache entries for different article IDs")
    @Test
    void getArticleByIdCreatesSeparateCacheEntriesForDifferentIds () throws EntityNotFoundException {
        //given
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(createTestArticle("abc123")));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(createTestArticle("def456")));
        
        //when
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        //then
        verify(articleRepository, times(1)).findById("abc123");
        verify(articleRepository, times(1)).findById("def456");
    }
    
    @DisplayName("addArticle evicts all_articles cache")
    @Test
    void addArticleEvictsAllArticlesCache ()
      throws IllegalArgumentCustomException {
        //given
        User mockUser = mock(User.class);
        Subject mockSubject = mock(Subject.class);
        
        when(mockUser.getId()).thenReturn("user123");
        when(mockSubject.getId()).thenReturn(1);
//        when(userRepository.findById("user123")).thenReturn(Optional.of(mockUser));
        when(subjectRepository.findById(1)).thenReturn(Optional.of(mockSubject));
        when(articleRepository.existsArticleById(anyString())).thenReturn(false);
        when(articleRepository.save(any(Article.class))).thenReturn(createTestArticle("new123"));
        when(articleRepository.findAll()).thenReturn(List.of(createTestArticle("abc123")));
        
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        Cache allArticlesCache = cacheManager.getCache("all_articles");
        assertNotNull(allArticlesCache);
        assertNotNull(allArticlesCache.get("all"));
        
        //when
        articleService.addArticle("New Title", "New Content", "user123", 1, "SIMPLE");
        
        //then
        assertNull(allArticlesCache.get("all"));
    }
    
    @DisplayName("deleteArticle evicts all_articles cache and specific article cache entry")
    @Test
    void deleteArticleEvictsFromBothCaches ()
      throws EntityNotFoundException, IllegalArgumentCustomException, ForbiddenOperationException {
        //given
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        when(articleRepository.existsArticleById("abc123")).thenReturn(true);
        when(articleRepository.findAll()).thenReturn(List.of(mockArticle));
        
        articleService.getArticleById("abc123");
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        
        Cache articleCache = cacheManager.getCache("article");
        Cache allArticlesCache = cacheManager.getCache("all_articles");
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(allArticlesCache.get("all"));
        
        //when
        articleService.deleteArticle("abc123", REQUESTER_USER_ID);
        
        //then
        assertNull(articleCache.get("abc123"));
        assertNull(allArticlesCache.get("all"));
    }
    
    @DisplayName("deleteArticle does not evict other article entries from article cache")
    @Test
    void deleteArticleDoesNotEvictOtherArticleEntries () throws EntityNotFoundException, ForbiddenOperationException {
        //given
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(createTestArticle("abc123")));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(createTestArticle("def456")));
        when(articleRepository.existsArticleById("abc123")).thenReturn(true);
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        Cache articleCache = cacheManager.getCache("article");
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
        
        //when
        articleService.deleteArticle("abc123", REQUESTER_USER_ID);
        
        //then
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
    }
    
    @DisplayName("editArticle evicts all_articles cache and specific article cache entry")
    @Test
    void editArticleEvictsFromBothCaches ()
      throws EntityNotFoundException, IllegalArgumentCustomException, ForbiddenOperationException {
        //given
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        when(articleRepository.save(any(Article.class))).thenReturn(mockArticle);
        when(articleRepository.findAll()).thenReturn(List.of(mockArticle));
        
        articleService.getArticleById("abc123");
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        
        Cache articleCache = cacheManager.getCache("article");
        Cache allArticlesCache = cacheManager.getCache("all_articles");
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(allArticlesCache.get("all"));
        
        //when
        articleService.editArticle("abc123", "Updated Title", "Updated Content", "INTERMEDIATE", REQUESTER_USER_ID);
        
        //then
        assertNull(articleCache.get("abc123"));
        assertNull(allArticlesCache.get("all"));
    }
    
    @DisplayName("editArticle does not evict other article entries from article cache")
    @Test
    void editArticleDoesNotEvictOtherArticleEntries () throws EntityNotFoundException, ForbiddenOperationException {
        //given
        Article mockArticle1 = createTestArticle("abc123");
        Article mockArticle2 = createTestArticle("def456");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle1));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(mockArticle2));
        when(articleRepository.save(any(Article.class))).thenReturn(mockArticle1);
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        Cache articleCache = cacheManager.getCache("article");
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
        
        //when
        articleService.editArticle("abc123", "Updated Title", "Updated Content", "INTERMEDIATE", REQUESTER_USER_ID);
        
        //then
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
    }
    
    @DisplayName("all_articles cache is populated under key 'all' after first getAllArticles call")
    @Test
    void allArticlesCacheIsPopulatedUnderKeyAll () throws IllegalArgumentCustomException {
        //given
        when(articleRepository.findAll()).thenReturn(List.of(createTestArticle("abc123")));
        
        //when
        articleService.getAllArticles(null, 0, 10, "id", true, null, null);
        
        //then
        Cache cache = cacheManager.getCache("all_articles");
        assertNotNull(cache);
        assertNotNull(cache.get("all"));
    }
    
    private Article createTestArticle (String id) {
        Article article = new Article();
        article.setId(id);
        article.setTitle("Test Article " + id);
        article.setContent("Test Content " + id);
        article.setDatePosted(LocalDateTime.now());
        article.setComplexity(ArticleComplexity.SIMPLE);
        User author = new User(REQUESTER_USER_ID, "Test Author", "author@test.com", "pass", null);
        article.setAuthor(author);
        article.setSubject(new Subject());
        return article;
    }
    
    @Configuration
    @EnableCaching
    static class TestCacheConfig {
        @Bean
        public CacheManager cacheManager () {
            SimpleCacheManager cacheManager = new SimpleCacheManager();
            cacheManager.setCaches(Arrays.asList(
              new ConcurrentMapCache("content"),
              new ConcurrentMapCache("article"),
              new ConcurrentMapCache("all_articles")
            ));
            cacheManager.initializeCaches();
            return cacheManager;
        }
        
        @Bean
        public ArticleRepository articleRepository () {
            return mock(ArticleRepository.class);
        }
        
        @Bean
        public ArticleRatingRepository articleRatingRepository () {
            return mock(ArticleRatingRepository.class);
        }
        
        @Bean
        public SubjectRepository subjectRepository () {
            return mock(SubjectRepository.class);
        }
        
        @Bean
        SubjectService subjectService (SubjectRepository subjectRepository) {
            return new SubjectService(subjectRepository);
        }
        
        
        @Bean
        public ArticleCacheService articleCacheService (ArticleRepository articleRepository) {
            return new ArticleCacheService(articleRepository);
        }
        
        @Bean
        public AuthenticationService authenticationService (
        ) {
            return mock(AuthenticationService.class);
        }
        
        @Bean
        public ArticleService articleService (
          ArticleRepository articleRepository,
          ArticleRatingRepository ratingRepository,
          SubjectRepository subjectRepository,
          ArticleCacheService articleCacheService,
          SubjectService subjectService,
          AuthenticationService authenticationService
        ) {
            return new ArticleService(
              articleRepository,
              ratingRepository,
              subjectRepository,
              articleCacheService,
              subjectService,
              authenticationService
            );
        }
    }
}

