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
    private static final String ARTICLES_CACHE_NAME = "content";
    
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
        //given
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        //when
        Cache.ValueWrapper wrapper = articleCache.get("article:1");
        
        //then
        assertNotNull(wrapper);
        Article cachedArticle = (Article) wrapper.get();
        assertNotNull(cachedArticle);
        assertEquals("Test Article", cachedArticle.getTitle());
        assertEquals("Test Content", cachedArticle.getContent());
    }
    
    @Test
    void testCacheMultipleArticles () {
        //given
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        Article article3 = createTestArticle("3", "Article 3", "Content 3");
        
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        articleCache.put("article:3", article3);
        
        //when
        int cacheSize = articleCache.getNativeCache().size();
        
        //then
        assertEquals(3, cacheSize);
        assertNotNull(articleCache.get("article:1"));
        assertNotNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
    }
    
    @Test
    void testRetrieveArticleWithType () {
        //given
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        //when
        Article cachedArticle = articleCache.get("article:1", Article.class);
        
        //then
        assertNotNull(cachedArticle);
        assertEquals("Test Article", cachedArticle.getTitle());
        assertEquals(ArticleComplexity.SIMPLE, cachedArticle.getComplexity());
    }
    
    @Test
    void testArticleCacheEvictionLRU () {
        //given
        for (int i = 0; i < articleCache.getCapacity(); i++) {
            articleCache.put(
              "article:" + (i + 1),
              new Article(
                "id", "Title " + (i + 1),
                "Content " + (i + 1), LocalDateTime.now(), new User(),
                ArticleComplexity.SIMPLE, new Subject(), null, null, null, null
              )
            );
        }
        
        //when
        articleCache.put("article:last", new Article(
          "id", "Title:last ",
          "Content:last ", LocalDateTime.now(), new User(),
          ArticleComplexity.SIMPLE, new Subject(), null, null, null, null
        ));
        
        //then
        assertEquals(10, articleCache.getNativeCache().size());
        assertNull(articleCache.get("article:1"));
        assertNotNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testArticleCacheAccessUpdatesRecency () {
        //given
        for (int i = 0; i < articleCache.getCapacity(); i++) {
            articleCache.put(
              "article:" + (i + 1),
              new Article(
                "id", "Title " + (i + 1),
                "Content " + (i + 1), LocalDateTime.now(), new User(),
                ArticleComplexity.SIMPLE, new Subject(), null, null, null, null
              )
            );
        }
        
        //when
        articleCache.get("article:1");
        articleCache.put(
          "article:last", new Article(
            "id", "Last Article", "Last Content",
            LocalDateTime.now(), new User(), ArticleComplexity.SIMPLE, new Subject(), null, null, null, null
          )
        );
        
        //then
        assertEquals(10, articleCache.getNativeCache().size());
        assertNotNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testEvictArticleFromCache () {
        //given
        Article article = createTestArticle("1", "Test Article", "Test Content");
        articleCache.put("article:1", article);
        
        //when
        articleCache.evict("article:1");
        
        //then
        assertNull(articleCache.get("article:1"));
    }
    
    @Test
    void testClearAllArticlesFromCache () {
        //given
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        
        //when
        articleCache.clear();
        
        //then
        assertEquals(0, articleCache.getNativeCache().size());
        assertNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
    }
    
    @Test
    @SuppressWarnings("DataFlowIssue")
    void testArticleCacheWithCallable () {
        //given
        String articleId = "article:1";
        
        //when
        Article article = articleCache.get(
          articleId, () -> createTestArticle("1", "Lazy Article", "Lazy Content"));
        
        //then
        assertNotNull(article);
        assertEquals("Lazy Article", article.getTitle());
        
        //when
        Article cachedArticle = articleCache.get(
          articleId, () -> createTestArticle("1", "Different Title", "Different Content"));
        
        //then
        assertEquals("Lazy Article", cachedArticle.getTitle());
    }
    
    @Test
    void testMultipleCacheOperations () {
        //given
        Article article1 = createTestArticle("1", "Article 1", "Content 1");
        Article article2 = createTestArticle("2", "Article 2", "Content 2");
        Article article3 = createTestArticle("3", "Article 3", "Content 3");
        
        // Add content
        articleCache.put("article:1", article1);
        articleCache.put("article:2", article2);
        articleCache.put("article:3", article3);
        
        //when
        Article retrieved = articleCache.get("article:1", Article.class);
        
        //then
        assertNotNull(retrieved);
        
        //when
        articleCache.evict("article:2");
        Article article4 = createTestArticle("4", "Article 4", "Content 4");
        articleCache.put("article:4", article4);
        
        //then
        assertEquals(3, articleCache.getNativeCache().size());
        assertNotNull(articleCache.get("article:1"));
        assertNull(articleCache.get("article:2"));
        assertNotNull(articleCache.get("article:3"));
        assertNotNull(articleCache.get("article:4"));
    }
    
    @Test
    void testGetCacheNames () {
        //given
        
        //when
        var cacheNames = cacheManager.getCacheNames();
        
        //then
        assertTrue(cacheNames.contains(ARTICLES_CACHE_NAME));
        assertEquals(1, cacheNames.size());
    }
    
    @Test
    void testMultipleCacheTypes () {
        //given
        cacheManager.newCache("comments", String.class);
        cacheManager.newCache("ratings", Integer.class);
        
        //when
        var cacheNames = cacheManager.getCacheNames();
        
        //then
        assertEquals(3, cacheNames.size());
        assertTrue(cacheNames.contains(ARTICLES_CACHE_NAME));
        assertTrue(cacheNames.contains("comments"));
        assertTrue(cacheNames.contains("ratings"));
    }
}

