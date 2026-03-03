package org.compedia.articles.services;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.articles.repositories.SubjectRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.repositories.UserRepository;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(ArticleServiceCacheTest.TestCacheConfig.class)
class ArticleServiceCacheTest {
    
    @Autowired
    private ArticleRepository articleRepository;
    
    @Autowired
    private ArticleRatingRepository ratingRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private SubjectRepository subjectRepository;
    
    @Autowired
    private CacheManager cacheManager;
    
    @Autowired
    private ArticleService articleService;
    
    @BeforeEach
    void setUp() {
        reset(articleRepository, ratingRepository, userRepository, subjectRepository);
        
        Cache articlesCache = cacheManager.getCache("articles");
        Cache articleCache = cacheManager.getCache("article");
        if (articlesCache != null) {
            articlesCache.clear();
        }
        if (articleCache != null) {
            articleCache.clear();
        }
    }
    
    @DisplayName("getAllArticles caches result on first call")
    @Test
    void getAllArticlesCachesResultOnFirstCall() throws IllegalArgumentCustomException {
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(mockArticles, PageRequest.of(0, 10), 2));
        
        PagedArticlesDTO result = articleService.getAllArticles(0, 10, "id", true);
        
        assertNotNull(result);
        assertEquals(2, result.articles().size());
        verify(articleRepository, times(1)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getAllArticles returns cached result on subsequent calls with same parameters")
    @Test
    void getAllArticlesReturnsCachedResultOnSubsequentCalls() throws IllegalArgumentCustomException {
        List<Article> mockArticles = List.of(createTestArticle("abc123"), createTestArticle("def456"));
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(mockArticles, PageRequest.of(0, 10), 2));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(0, 10, "id", true);
        
        verify(articleRepository, times(1)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getAllArticles creates separate cache entries for different page numbers")
    @Test
    void getAllArticlesCreatesSeparateCacheEntriesForDifferentPages() throws IllegalArgumentCustomException {
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(1, 10, "id", true);
        
        verify(articleRepository, times(2)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getAllArticles creates separate cache entries for different page sizes")
    @Test
    void getAllArticlesCreatesSeparateCacheEntriesForDifferentSizes() throws IllegalArgumentCustomException {
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(0, 20, "id", true);
        
        verify(articleRepository, times(2)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getAllArticles creates separate cache entries for different sort fields")
    @Test
    void getAllArticlesCreatesSeparateCacheEntriesForDifferentSortFields() throws IllegalArgumentCustomException {
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(0, 10, "title", true);
        
        verify(articleRepository, times(2)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getAllArticles creates separate cache entries for different sort directions")
    @Test
    void getAllArticlesCreatesSeparateCacheEntriesForDifferentSortDirections() throws IllegalArgumentCustomException {
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(0, 10, "id", false);
        
        verify(articleRepository, times(2)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("getArticleById caches result on first call")
    @Test
    void getArticleByIdCachesResultOnFirstCall() throws WrongArticleIdFormat, EntityNotFoundException {
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        
        Article result = articleService.getArticleById("abc123");
        
        assertNotNull(result);
        assertEquals("abc123", result.getId());
        verify(articleRepository, times(1)).findById("abc123");
    }
    
    @DisplayName("getArticleById returns cached result on subsequent calls")
    @Test
    void getArticleByIdReturnsCachedResultOnSubsequentCalls() throws WrongArticleIdFormat, EntityNotFoundException {
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("abc123");
        articleService.getArticleById("abc123");
        
        verify(articleRepository, times(1)).findById("abc123");
    }
    
    @DisplayName("getArticleById creates separate cache entries for different article IDs")
    @Test
    void getArticleByIdCreatesSeparateCacheEntriesForDifferentIds() throws WrongArticleIdFormat, EntityNotFoundException {
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(createTestArticle("abc123")));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(createTestArticle("def456")));
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        verify(articleRepository, times(1)).findById("abc123");
        verify(articleRepository, times(1)).findById("def456");
    }
    
    @DisplayName("addArticle evicts all entries from articles cache")
    @Test
    void addArticleEvictsAllEntriesFromArticlesCache() throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        User mockUser = mock(User.class);
        Subject mockSubject = mock(Subject.class);
        
        when(mockUser.getId()).thenReturn("user123");
        when(mockSubject.getId()).thenReturn(1);
        when(userRepository.findById("user123")).thenReturn(Optional.of(mockUser));
        when(subjectRepository.findById(1)).thenReturn(Optional.of(mockSubject));
        when(articleRepository.existsArticleById(anyString())).thenReturn(false);
        when(articleRepository.save(any(Article.class))).thenReturn(createTestArticle("new123"));
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        Cache articlesCache = cacheManager.getCache("articles");
        assertNotNull(articlesCache);
        assertNotNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
        
        articleService.addArticle("New Title", "New Content", "user123", 1, "SIMPLE");
        
        assertNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
    }
    
    @DisplayName("deleteArticle evicts all entries from articles cache and specific entry from article cache")
    @Test
    void deleteArticleEvictsFromBothCaches() throws WrongArticleIdFormat, EntityNotFoundException, IllegalArgumentCustomException {
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        when(articleRepository.existsArticleById("abc123")).thenReturn(true);
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(mockArticle), PageRequest.of(0, 10), 1));
        
        articleService.getArticleById("abc123");
        articleService.getAllArticles(0, 10, "id", true);
        
        Cache articleCache = cacheManager.getCache("article");
        Cache articlesCache = cacheManager.getCache("articles");
        assertNotNull(articleCache);
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articlesCache);
        assertNotNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
        
        articleService.deleteArticle("abc123");
        
        assertNull(articleCache.get("abc123"));
        assertNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
    }
    
    @DisplayName("deleteArticle does not evict other article entries from article cache")
    @Test
    void deleteArticleDoesNotEvictOtherArticleEntries() throws WrongArticleIdFormat, EntityNotFoundException {
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(createTestArticle("abc123")));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(createTestArticle("def456")));
        when(articleRepository.existsArticleById("abc123")).thenReturn(true);
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        Cache articleCache = cacheManager.getCache("article");
        assertNotNull(articleCache);
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
        
        articleService.deleteArticle("abc123");
        
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
    }
    
    @DisplayName("editArticle evicts all entries from articles cache and specific entry from article cache")
    @Test
    void editArticleEvictsFromBothCaches() throws EntityNotFoundException, WrongArticleIdFormat, MissingArgumentException, IllegalArgumentCustomException {
        Article mockArticle = createTestArticle("abc123");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle));
        when(articleRepository.save(any(Article.class))).thenReturn(mockArticle);
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(mockArticle), PageRequest.of(0, 10), 1));
        
        articleService.getArticleById("abc123");
        articleService.getAllArticles(0, 10, "id", true);
        
        Cache articleCache = cacheManager.getCache("article");
        Cache articlesCache = cacheManager.getCache("articles");
        assertNotNull(articleCache);
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articlesCache);
        assertNotNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
        
        articleService.editArticle("abc123", "Updated Title", "Updated Content", "MEDIUM");
        
        assertNull(articleCache.get("abc123"));
        assertNull(articlesCache.get("page:0:size:10:sortBy:id:ascending:true"));
    }
    
    @DisplayName("editArticle does not evict other article entries from article cache")
    @Test
    void editArticleDoesNotEvictOtherArticleEntries() throws EntityNotFoundException, WrongArticleIdFormat, MissingArgumentException {
        Article mockArticle1 = createTestArticle("abc123");
        Article mockArticle2 = createTestArticle("def456");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle1));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(mockArticle2));
        when(articleRepository.save(any(Article.class))).thenReturn(mockArticle1);
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        Cache articleCache = cacheManager.getCache("article");
        assertNotNull(articleCache);
        assertNotNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
        
        articleService.editArticle("abc123", "Updated Title", "Updated Content", "MEDIUM");
        
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
    }
    
    @DisplayName("multiple edits to same article evict only that article from cache each time")
    @Test
    void multipleEditsEvictOnlySameArticle() throws EntityNotFoundException, WrongArticleIdFormat, MissingArgumentException {
        Article mockArticle1 = createTestArticle("abc123");
        Article mockArticle2 = createTestArticle("def456");
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle1));
        when(articleRepository.findById("def456")).thenReturn(Optional.of(mockArticle2));
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        articleService.getArticleById("abc123");
        articleService.getArticleById("def456");
        
        Cache articleCache = cacheManager.getCache("article");
        
        articleService.editArticle("abc123", "Update 1", null, null);
        assertNotNull(articleCache);
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
        
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(mockArticle1));
        articleService.getArticleById("abc123");
        
        articleService.editArticle("abc123", "Update 2", null, null);
        assertNull(articleCache.get("abc123"));
        assertNotNull(articleCache.get("def456"));
    }
    
    @DisplayName("cache key generation uses all pagination parameters correctly")
    @Test
    void cacheKeyGenerationUsesAllParameters() throws IllegalArgumentCustomException {
        when(articleRepository.findAllArticles(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(createTestArticle("abc123")), PageRequest.of(0, 10), 1));
        
        articleService.getAllArticles(0, 10, "id", true);
        articleService.getAllArticles(1, 10, "id", true);
        articleService.getAllArticles(0, 20, "id", true);
        articleService.getAllArticles(0, 10, "title", true);
        articleService.getAllArticles(0, 10, "id", false);
        
        Cache cache = cacheManager.getCache("articles");
        assertNotNull(cache);
        assertNotNull(cache.get("page:0:size:10:sortBy:id:ascending:true"));
        assertNotNull(cache.get("page:1:size:10:sortBy:id:ascending:true"));
        assertNotNull(cache.get("page:0:size:20:sortBy:id:ascending:true"));
        assertNotNull(cache.get("page:0:size:10:sortBy:title:ascending:true"));
        assertNotNull(cache.get("page:0:size:10:sortBy:id:ascending:false"));
    }
    
    private Article createTestArticle(String id) {
        Article article = new Article();
        article.setId(id);
        article.setTitle("Test Article " + id);
        article.setContent("Test Content " + id);
        article.setDatePosted(LocalDateTime.now());
        article.setComplexity(ArticleComplexity.SIMPLE);
        article.setAuthor(new User());
        article.setSubject(new Subject());
        return article;
    }
    
    @Configuration
    @EnableCaching
    static class TestCacheConfig {
        @Bean
        public CacheManager cacheManager() {
            SimpleCacheManager cacheManager = new SimpleCacheManager();
            cacheManager.setCaches(Arrays.asList(
                new ConcurrentMapCache("articles"),
                new ConcurrentMapCache("article")
            ));
            cacheManager.initializeCaches();
            return cacheManager;
        }
        
        @Bean
        public ArticleRepository articleRepository() {
            return mock(ArticleRepository.class);
        }
        
        @Bean
        public ArticleRatingRepository articleRatingRepository() {
            return mock(ArticleRatingRepository.class);
        }
        
        @Bean
        public UserRepository userRepository() {
            return mock(UserRepository.class);
        }
        
        @Bean
        public SubjectRepository subjectRepository() {
            return mock(SubjectRepository.class);
        }
        
        @Bean
        public ArticleService articleService(
            ArticleRepository articleRepository,
            ArticleRatingRepository ratingRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository
        ) {
            return new ArticleService(
                articleRepository,
                ratingRepository,
                userRepository,
                subjectRepository
            );
        }
    }
}


