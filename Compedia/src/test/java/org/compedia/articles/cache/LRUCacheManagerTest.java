package org.compedia.articles.cache;

import org.compedia.common.cache.LRUCache;
import org.compedia.common.cache.LRUCacheManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import static org.junit.jupiter.api.Assertions.*;

class LRUCacheManagerTest {
    private LRUCacheManager cacheManager;

    @BeforeEach
    void setUp() {
        cacheManager = new LRUCacheManager(5);
    }

    @Test
    void testCacheManagerCreation() {
        // given
        // when
        // then
        assertNotNull(cacheManager);
        assertEquals(5, cacheManager.getCapacity());
        assertEquals(0, cacheManager.getCacheNames().size());
    }

    @Test
    void testNewCacheCreation() {
        // given
        // when
        cacheManager.newCache("content", String.class);
        Cache cache = cacheManager.getCache("content");
        // then
        assertNotNull(cache);
        assertEquals("content", cache.getName());
    }

    @Test
    void testMultipleCachesCreation() {
        // given
        // when
        cacheManager.newCache("content", String.class);
        cacheManager.newCache("users", String.class);
        cacheManager.newCache("comments", String.class);
        // then
        assertEquals(3, cacheManager.getCacheNames().size());
        assertNotNull(cacheManager.getCache("content"));
        assertNotNull(cacheManager.getCache("users"));
        assertNotNull(cacheManager.getCache("comments"));
    }

    @Test
    void testDuplicateCacheThrowsException() {
        // given
        cacheManager.newCache("content", String.class);
        // when
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> cacheManager.newCache("content", String.class)
        );
        // then
        assertTrue(exception.getMessage().contains("already exists"));
    }

    @Test
    void testNullCacheNameThrowsException() {
        // given
        // when
        // then
        assertThrows(NullPointerException.class,
            () -> cacheManager.newCache(null, String.class));
    }

    @Test
    void testNullTypeThrowsException() {
        // given
        // when
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> cacheManager.newCache("content", null)
        );
        // then
        assertTrue(exception.getMessage().contains("type cannot be null"));
    }

    @Test
    void testCacheLimitExceeded() {
        // given
        // when
        // Create caches up to the capacity limit
        for (int i = 0; i < cacheManager.getCapacity(); i++) {
            cacheManager.newCache("cache" + i, String.class);
        }
        // then
        // Adding one more should throw exception
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> cacheManager.newCache("cacheLimitExceeded", String.class)
        );

        assertTrue(exception.getMessage().contains("Cache limit reached"));
    }

    @Test
    void testGetCacheNames() {
        // given
        // when
        cacheManager.newCache("content", String.class);
        cacheManager.newCache("users", String.class);
        var cacheNames = cacheManager.getCacheNames();
        // then
        assertTrue(cacheNames.contains("content"));
        assertTrue(cacheNames.contains("users"));
        assertEquals(2, cacheNames.size());
    }

    @Test
    void testGetNonExistentCache() {
        // given
        // when
        Cache cache = cacheManager.getCache("nonexistent");
        // then
        assertNull(cache);
    }

    @Test
    void testCacheTypeValidation() {
        // given
        cacheManager.newCache("content", String.class);
        // when
        Cache cache = cacheManager.getCache("content");
        // then
        assertNotNull(cache);
        assertInstanceOf(LRUCache.class, cache);
    }

    @Test
    void testGetCacheNamesAfterMultipleCreations() {
        // given
        // when
        cacheManager.newCache("content", String.class);
        cacheManager.newCache("comments", String.class);
        cacheManager.newCache("ratings", String.class);
        var names = cacheManager.getCacheNames();
        // then
        assertEquals(3, names.size());
        assertTrue(names.containsAll(java.util.List.of("content", "comments", "ratings")));
    }

    @Test
    void testCreateCacheWithDifferentTypes() {
        // given
        // when
        cacheManager.newCache("stringCache", String.class);
        cacheManager.newCache("integerCache", Integer.class);
        cacheManager.newCache("doubleCache", Double.class);
        // then
        assertEquals(3, cacheManager.getCacheNames().size());
        assertNotNull(cacheManager.getCache("stringCache"));
        assertNotNull(cacheManager.getCache("integerCache"));
        assertNotNull(cacheManager.getCache("doubleCache"));
    }

    @Test
    void testCacheCapacityLimit() {
        // given
        assertEquals(5, cacheManager.getCapacity());

        // Create exactly 5 caches
        for (int i = 1; i <= 5; i++) {
            cacheManager.newCache("cache" + i, String.class);
        }

        assertEquals(5, cacheManager.getCacheNames().size());
        // when
        // then
        // 6th cache should fail
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> cacheManager.newCache("cache6", String.class)
        );

        assertTrue(exception.getMessage().contains("5"));
    }
}
