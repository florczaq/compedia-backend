package org.compedia.articles.cache;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.cache.expiration.ExpirableCache;
import org.compedia.articles.cache.expiration.annotations.EvictExpiredEntries;
import org.springframework.cache.Cache;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;


@Slf4j
@EvictExpiredEntries
public class LRUCache implements Cache, ExpirableCache {
    @Getter
    private final int capacity;
    private final LinkedHashMap<Object, Object> cacheMap;
    private final HashMap<Object, Long> uploadTimestamps;
    private final String name;
    private final long EXPIRATION_TIME_MILLIS;
    
    public LRUCache (String name, int capacity, long expirationTimeMillis) {
        this.capacity = capacity;
        this.name = name;
        this.uploadTimestamps = new HashMap<>();
        this.EXPIRATION_TIME_MILLIS = expirationTimeMillis;
        this.cacheMap = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry (Map.Entry<Object, Object> eldest) {
                return size() > capacity;
            }
        };
    }
    
    @Override
    @NonNull
    public String getName () {
        return name;
    }
    
    @Override
    @NonNull
    public LinkedHashMap<Object, Object> getNativeCache () {
        return cacheMap;
    }
    
    @Override
    @Nullable
    public ValueWrapper get (@NonNull Object key) {
        Object value = getIfPresentAndNotExpired(key);
        if (value == null) {
            return null;
        }
        
        // Access to update order in the access-ordered LinkedHashMap
        cacheMap.get(key);
        log.info("Cache hit for key: {}", key);
        return () -> value;
    }
    
    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T get (@NonNull Object key, @Nullable Class<T> type) {
        Object value = getIfPresentAndNotExpired(key);
        if (value == null) {
            return null;
        }
        
        if (type != null) {
            if (!type.isInstance(value)) {
                return null;
            }
            log.info("Cache hit for key: {} 2", key);
            return type.cast(value);
        }
        // No specific type requested - return stored value (may be null)
        log.info("Cache hit for key: {} 2", key);
        return (T) value;
    }
    
    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T> T get (@NonNull Object key, @NonNull Callable<T> valueLoader) {
        try {
            // Use containsKey so that a stored null value is considered a cache hit
            if (cacheMap.containsKey(key)) {
                return (T) cacheMap.get(key);
            }
            
            log.info("Cache miss for key: {} 3 - loading value", key);
            T newValue = valueLoader.call();
            this.put(key, newValue);
            return newValue;
        } catch (Exception e) {
            throw new RuntimeException("Value loader threw an exception", e);
        }
    }
    
    @Override
    public void put (@NonNull Object key, Object value) {
        cacheMap.put(key, value);
        uploadTimestamps.put(key, System.currentTimeMillis());
    }
    
    @Override
    public void evict (@NonNull Object key) {
        cacheMap.remove(key);
        uploadTimestamps.remove(key);
    }
    
    @Override
    public void clear () {
        cacheMap.clear();
        uploadTimestamps.clear();
    }
    
    @Override
    public void evictExpiredEntries () {
        long now = System.currentTimeMillis();
        uploadTimestamps
          .entrySet()
          .removeIf(entry -> {
              if (now - entry.getValue() >= EXPIRATION_TIME_MILLIS) {
                  Object key = entry.getKey();
                  cacheMap.remove(key);
                  log.info("Evicted expired cache entry with key: {}", key);
                  return true;
              }
              return false;
          });
    }
    
    @Nullable
    private Object getIfPresentAndNotExpired (@NonNull Object key) {
        Long timestamp = uploadTimestamps.get(key);
        if (timestamp == null) {
            return null;
        }
        
        long now = System.currentTimeMillis();
        if (now - timestamp > EXPIRATION_TIME_MILLIS) {
            cacheMap.remove(key);
            uploadTimestamps.remove(key);
            log.info("Cache entry for key: {} has expired and was removed", key);
            return null;
        }
        
        if (!cacheMap.containsKey(key)) {
            uploadTimestamps.remove(key);
            return null;
        }
        
        return cacheMap.get(key);
    }
    
}
