package org.compedia.articles.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import static org.junit.jupiter.api.Assertions.*;

class LRUCacheTest {
    private LRUCache cache;
    private static final String CACHE_NAME = "articles";
    private static final int CACHE_CAPACITY = 3;

    @BeforeEach
    void setUp() {
        cache = new LRUCache(CACHE_NAME, CACHE_CAPACITY, 1000 * 60 * 60 * 6); // 6 hours expiration time
    }

    @Test
    void testCacheCreation() {
        assertNotNull(cache);
        assertEquals(CACHE_NAME, cache.getName());
        assertEquals(CACHE_CAPACITY, cache.getCapacity());
    }

    @Test
    void testPutAndGet() {
        String key = "article1";
        String value = "Test Article Content";

        cache.put(key, value);
        Cache.ValueWrapper result = cache.get(key);

        assertNotNull(result);
        assertEquals(value, result.get());
    }

    @Test
    void testGetNonExistentKey() {
        Cache.ValueWrapper result = cache.get("nonexistent");
        assertNull(result);
    }

    @Test
    void testGetWithType() {
        String key = "article1";
        String value = "Test Article Content";

        cache.put(key, value);
        String result = cache.get(key, String.class);

        assertEquals(value, result);
    }

    @Test
    void testGetWithWrongType() {
        String key = "article1";
        String value = "Test Article Content";

        cache.put(key, value);
        Integer result = cache.get(key, Integer.class);

        assertNull(result);
    }

    @Test
    void testGetWithCallable() {
        String key = "article1";
        String expectedValue = "Loaded Article";

        String result = cache.get(key, () -> expectedValue);

        assertEquals(expectedValue, result);
        assertEquals(expectedValue, cache.get(key, String.class));
    }

    @Test
    void testGetWithCallableReturnsCache() {
        String key = "article1";
        String firstValue = "First Value";
        String secondValue = "Second Value";

        cache.put(key, firstValue);

        // Should return cached value, not call the loader
        String result = cache.get(key, () -> secondValue);

        assertEquals(firstValue, result);
    }

    @Test
    void testEvictKey() {
        String key = "article1";
        cache.put(key, "Test Content");

        assertNotNull(cache.get(key));

        cache.evict(key);

        assertNull(cache.get(key));
    }

    @Test
    void testClear() {
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");
        cache.put("article3", "Content 3");

        assertEquals(3, cache.getNativeCache().size());

        cache.clear();

        assertEquals(0, cache.getNativeCache().size());
    }

    @Test
    void testLRUEviction() {
        // Fill cache to capacity
        for (int i = 1; i <= CACHE_CAPACITY; i++) {
            cache.put("article" + i, "Content " + i);
        }

        assertEquals(CACHE_CAPACITY, cache.getNativeCache().size());

        // Adding one more should evict the least recently used (article1)
        cache.put("article:last", "Content last");

        assertEquals(CACHE_CAPACITY, cache.getNativeCache().size());
        assertNull(cache.get("article1"));
        assertNotNull(cache.get("article2"));
        assertNotNull(cache.get("article3"));
        assertNotNull(cache.get("article:last"));
    }

    @Test
    void testAccessUpdatesLRUOrder() {
        // Fill cache
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");
        cache.put("article3", "Content 3");

        // Access article1 to make it recently used
        cache.get("article1");

        // Add new item - should evict article2 (least recently used)
        cache.put("article4", "Content 4");

        assertEquals(3, cache.getNativeCache().size());
        assertNotNull(cache.get("article1"));
        assertNull(cache.get("article2"));
        assertNotNull(cache.get("article3"));
        assertNotNull(cache.get("article4"));
    }

    @Test
    void testPutNullValue() {
        String key = "article1";
        cache.put(key, null);

        Cache.ValueWrapper result = cache.get(key);
        assertNull(result);
    }

    @Test
    void testGetNativeCache() {
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");

        var nativeCache = cache.getNativeCache();
        assertNotNull(nativeCache);
        assertEquals(2, nativeCache.size());
        assertTrue(nativeCache.containsKey("article1"));
        assertTrue(nativeCache.containsKey("article2"));
    }

    @Test
    void testMultipleOperationsSequence() {
        // Test sequence of operations
        cache.put("a", "Value A");
        cache.put("b", "Value B");
        assertNotNull(cache.get("a"));

        cache.put("c", "Value C");
        cache.put("d", "Value D");

        // 'a' should be evicted
        assertNull(cache.get("b"));
        assertNotNull(cache.get("a"));

        cache.evict("a");
        assertNull(cache.get("a"));

        cache.put("e", "Value E");
        assertNotNull(cache.get("c"));
        assertNotNull(cache.get("d"));
        assertNotNull(cache.get("e"));
    }
}


