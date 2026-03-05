package org.compedia.articles.cache;

import lombok.Getter;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class LRUCacheManager implements CacheManager {
    private final Map<String, Cache> caches;
    @Getter
    private final int capacity;
    
    public LRUCacheManager (int capacity) {
        this.caches = new HashMap<>();
        this.capacity = capacity;
    }
    
    public <T> void newCache (String name, Class<T> type, int capacity) {
        if (name == null) {
            throw new NullPointerException("Cache name cannot be null.");
        }
        if (caches.containsKey(name)) {
            throw new IllegalArgumentException("Cache with name '" + name + "' already exists.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Cache type cannot be null.");
        }
        if (caches.size() >= this.capacity) {
            throw new IllegalStateException(
              "Cache limit reached. Cannot create more than " + this.capacity + " caches.");
        }
        
        caches.put(name, new LRUCache(name, capacity, 21_600_000L)); // Default expiration time of 6 hours
    }
    
    public <T> void newCache (String name, Class<T> type) {
        newCache(name, type, 10);
    }
    
    
    @Override
    @Nullable
    public Cache getCache (@NonNull String name) {
        return caches.get(name);
    }
    
    @Override
    @NonNull
    public Collection<String> getCacheNames () {
        return caches.keySet();
    }
}
