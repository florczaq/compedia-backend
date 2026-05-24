package org.compedia.articles.cache;

import org.compedia.common.cache.LRUCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import static org.junit.jupiter.api.Assertions.*;

class LRUCacheTest {
    private LRUCache cache;
    private static final String CACHE_NAME = "content";
    private static final int CACHE_CAPACITY = 3;

    @BeforeEach
    void setUp() {
        cache = new LRUCache(CACHE_NAME, CACHE_CAPACITY, 1000 * 60 * 60 * 6); // 6 hours expiration time
    }

    @Test
    void testCacheCreation() {
        // given

        // when
        assertNotNull(cache);
        // then
        assertEquals(CACHE_NAME, cache.getName());
        assertEquals(CACHE_CAPACITY, cache.getCapacity());
    }

    @Test
    void testPutAndGet() {
        // given
        String key = "article1";
        String value = "Test Article Content";

        // when
        cache.put(key, value);
        Cache.ValueWrapper result = cache.get(key);

        // then
        assertNotNull(result);
        assertEquals(value, result.get());
    }

    @Test
    void testGetNonExistentKey() {
        // given

        // when
        Cache.ValueWrapper result = cache.get("nonexistent");
        // then
        assertNull(result);
    }

    @Test
    void testGetWithType() {
        // given
        String key = "article1";
        String value = "Test Article Content";

        cache.put(key, value);
        // when
        String result = cache.get(key, String.class);

        // then
        assertEquals(value, result);
    }

    @Test
    void testGetWithWrongType() {
        // given
        String key = "article1";
        String value = "Test Article Content";

        cache.put(key, value);
        // when
        Integer result = cache.get(key, Integer.class);

        // then
        assertNull(result);
    }

    @Test
    void testGetWithCallable() {
        // given
        String key = "article1";
        String expectedValue = "Loaded Article";

        // when
        String result = cache.get(key, () -> expectedValue);

        // then
        assertEquals(expectedValue, result);
        assertEquals(expectedValue, cache.get(key, String.class));
    }

    @Test
    void testGetWithCallableReturnsCache() {
        // given
        String key = "article1";
        String firstValue = "First Value";
        String secondValue = "Second Value";

        cache.put(key, firstValue);

        // when
        // Should return cached value, not call the loader
        String result = cache.get(key, () -> secondValue);

        // then
        assertEquals(firstValue, result);
    }

    @Test
    void testEvictKey() {
        // given
        String key = "article1";
        cache.put(key, "Test Content");

        // when
        assertNotNull(cache.get(key));

        cache.evict(key);

        // then
        assertNull(cache.get(key));
    }

    @Test
    void testClear() {
        // given
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");
        cache.put("article3", "Content 3");

        assertEquals(3, cache.getNativeCache().size());

        // when
        cache.clear();

        // then
        assertEquals(0, cache.getNativeCache().size());
    }

    @Test
    void testLRUEviction() {
        // given
        // Fill cache to capacity
        for (int i = 1; i <= CACHE_CAPACITY; i++) {
            cache.put("article" + i, "Content " + i);
        }

        assertEquals(CACHE_CAPACITY, cache.getNativeCache().size());

        // when
        // Adding one more should evict the least recently used (article1)
        cache.put("article:last", "Content last");

        // then
        assertEquals(CACHE_CAPACITY, cache.getNativeCache().size());
        assertNull(cache.get("article1"));
        assertNotNull(cache.get("article2"));
        assertNotNull(cache.get("article3"));
        assertNotNull(cache.get("article:last"));
    }

    @Test
    void testAccessUpdatesLRUOrder() {
        // given
        // Fill cache
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");
        cache.put("article3", "Content 3");

        // Access article1 to make it recently used
        cache.get("article1");

        // when
        // Add new item - should evict article2 (least recently used)
        cache.put("article4", "Content 4");

        // then
        assertEquals(3, cache.getNativeCache().size());
        assertNotNull(cache.get("article1"));
        assertNull(cache.get("article2"));
        assertNotNull(cache.get("article3"));
        assertNotNull(cache.get("article4"));
    }

    @Test
    void testPutNullValue() {
        // given
        String key = "article1";
        cache.put(key, null);

        // when
        Cache.ValueWrapper result = cache.get(key);
        // then
        assertNull(result);
    }

    @Test
    void testGetNativeCache() {
        // given
        cache.put("article1", "Content 1");
        cache.put("article2", "Content 2");

        // when
        var nativeCache = cache.getNativeCache();
        // then
        assertNotNull(nativeCache);
        assertEquals(2, nativeCache.size());
        assertTrue(nativeCache.containsKey("article1"));
        assertTrue(nativeCache.containsKey("article2"));
    }

    @Test
    void testMultipleOperationsSequence() {
        // given
        // Test sequence of operations
        cache.put("a", "Value A");
        cache.put("b", "Value B");
        assertNotNull(cache.get("a"));

        cache.put("c", "Value C");
        cache.put("d", "Value D");

        // when
        // 'a' should be evicted
        assertNull(cache.get("b"));
        assertNotNull(cache.get("a"));

        cache.evict("a");
        assertNull(cache.get("a"));

        cache.put("e", "Value E");
        // then
        assertNotNull(cache.get("c"));
        assertNotNull(cache.get("d"));
        assertNotNull(cache.get("e"));
    }
}

