package org.compedia.articles.cache;

import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.security.authentication.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ArticleCachingIntegrationTest {
    private LRUCacheManager cacheManager;
    private LRUCache articleCache;
    private static final String ARTICLES_CACHE_NAME = "articles";
    
    @BeforeEach
    void setUp () {
        cacheManager = new LRUCacheManager(3);
        cacheManager.newCache(ARTICLES_CACHE_NAME, Article.class);
        articleCache = (LRUCache) cacheManager.getCache(ARTICLES_CACHE_NAME);
    }
    
    private Article createTestArticle (String id, String title, String content) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setContent(content);
        article.setDatePosted(LocalDateTime.now());
        article.setComplexity(ArticleComplexity.SIMPLE);
        return article;
    }
    
    @Test
    void testCacheSingleArticle () {
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        Cache.ValueWrapper wrapper = articleCache.get("article:1");
        assertNotNull(wrapper);
        Article cachedArticle = (Article) wrapper.get();
        assertNotNull(cachedArticle);
        assertEquals("Test Article", cachedArticle.getTitle());
        assertEquals("Test Content", cachedArticle.getContent());
    }
    
    @Test
    void testCacheMultipleArticles () {
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        Article article3 = createTestArticle("3", "Article 3", "Content 3");
        
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        articleCache.put("article:3", article3);
        
        assertEquals(3, articleCache.getNativeCache().size());
        assertNotNull(articleCache.get("article:1"));
        assertNotNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
    }
    
    @Test
    void testRetrieveArticleWithType () {
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        Article cachedArticle = articleCache.get("article:1", Article.class);
        
        assertNotNull(cachedArticle);
        assertEquals("Test Article", cachedArticle.getTitle());
        assertEquals(ArticleComplexity.SIMPLE, cachedArticle.getComplexity());
    }
    
    @Test
    void testArticleCacheEvictionLRU () {
        for (int i = 0; i < articleCache.getCapacity(); i++) {
            articleCache.put(
              "article:" + (i + 1),
              new Article(
                "id", "Title " + (i + 1),
                "Content " + (i + 1), LocalDateTime.now(), new User(),
                ArticleComplexity.SIMPLE, new Subject()
              )
            );
        }
        
        assertEquals(10, articleCache.getNativeCache().size());
        
        // Add fourth article - should evict the least recently used (article1)
        articleCache.put("article:last", new Article(
          "id", "Title:last ",
          "Content:last ", LocalDateTime.now(), new User(),
          ArticleComplexity.SIMPLE, new Subject()
        ));
        
        assertEquals(10, articleCache.getNativeCache().size());
        assertNull(articleCache.get("article:1"));
        assertNotNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testArticleCacheAccessUpdatesRecency () {
        
        for (int i = 0; i < articleCache.getCapacity(); i++) {
            articleCache.put(
              "article:" + (i + 1),
              new Article(
                "id", "Title " + (i + 1),
                "Content " + (i + 1), LocalDateTime.now(), new User(),
                ArticleComplexity.SIMPLE, new Subject()
              )
            );
        }
        
        // Access article1 to mark it as recently used
        articleCache.get("article:1");
        
        // Add article4 - should evict article2 (least recently used)
        articleCache.put(
          "article:last", new Article(
            "id", "Last Article", "Last Content",
            LocalDateTime.now(), new User(), ArticleComplexity.SIMPLE, new Subject()
          )
        );
        
        assertEquals(10, articleCache.getNativeCache().size());
        assertNotNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testEvictArticleFromCache () {
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        assertNotNull(articleCache.get("article:1"));
        
        articleCache.evict("article:1");
        
        assertNull(articleCache.get("article:1"));
    }
    
    @Test
    void testClearAllArticlesFromCache () {
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        
        assertEquals(2, articleCache.getNativeCache().size());
        
        articleCache.clear();
        
        assertEquals(0, articleCache.getNativeCache().size());
        assertNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
    }
    
    @Test
    void testArticleCacheWithCallable () throws Exception {
        String articleId = "article:1";
        
        Article article = articleCache.get(
          articleId, () -> createTestArticle("1", "Lazy Article", "Lazy Content"));
        
        assertNotNull(article);
        assertEquals("Lazy Article", article.getTitle());
        
        Article cachedArticle = articleCache.get(
          articleId, () -> createTestArticle("1", "Different Title", "Different Content"));
        
        assertEquals("Lazy Article", cachedArticle.getTitle());
    }
    
    @Test
    void testMultipleCacheOperations () {
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        Article article3 = createTestArticle("3", "Article 3", "Content 3");
        
        // Add articles
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        articleCache.put("article:3", article3);
        
        assertEquals(3, articleCache.getNativeCache().size());
        
        // Access article 1
        Article retrieved = articleCache.get("article:1", Article.class);
        assertNotNull(retrieved);
        
        // Evict article 2
        articleCache.evict("article:2");
        assertEquals(2, articleCache.getNativeCache().size());
        
        // Add article 4 - should have space
        Article article4 = createTestArticle("4", "Article 4", "Content 4");
        articleCache.put("article:4", article4);
        
        assertEquals(3, articleCache.getNativeCache().size());
        assertNotNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testGetCacheNames () {
        var cacheNames = cacheManager.getCacheNames();
        
        assertTrue(cacheNames.contains(ARTICLES_CACHE_NAME));
        assertEquals(1, cacheNames.size());
    }
    
    @Test
    void testMultipleCacheTypes () {
        cacheManager.newCache("comments", String.class);
        cacheManager.newCache("ratings", Integer.class);
        
        assertEquals(3, cacheManager.getCacheNames().size());
        assertTrue(cacheManager.getCacheNames().contains(ARTICLES_CACHE_NAME));
        assertTrue(cacheManager.getCacheNames().contains("comments"));
        assertTrue(cacheManager.getCacheNames().contains("ratings"));
    }
}

