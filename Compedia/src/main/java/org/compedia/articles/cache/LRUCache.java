package org.compedia.articles.cache;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;

@Slf4j
public class LRUCache implements Cache {
    @Getter
    private final int capacity;
    private final LinkedHashMap<Object, Object> cacheMap;
    private final String name;
    
    public LRUCache (String name, int capacity) {
        this.capacity = capacity;
        this.name = name;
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
        if (cacheMap.containsKey(key)) {
            cacheMap.get(key); // Access to update order
            log.info("Cache hit for key: {}", key);
            return () -> cacheMap.get(key);
        }
        return null;
    }
    
    @Override
    @Nullable
    public <T> T get (@NonNull Object key, @Nullable Class<T> type) {
        var value = cacheMap.get(key);
        
        if (value == null) {
            return null;
        }
        
        if (type != null && !type.isInstance(value)) {
            return null;
        }
        log.info("Cache hit for key: {} 2", key);
        return Objects.requireNonNull(type).cast(value);
    }
    
    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T>  T get (@NonNull Object key, @NonNull Callable<T> valueLoader) {
        try {
            Object value = cacheMap.get(key);
            if (value != null) {
                return (T) value;
            }
            
            log.info("Cache hit for key: {} 3", key);
            T newValue = valueLoader.call();
            cacheMap.put(key, newValue);
            return newValue;
        } catch (Exception e) {
            throw new RuntimeException("Value loader threw an exception", e);
        }
    }
    
    @Override
    public void put (@NonNull Object key, Object value) {
        cacheMap.put(key, value);
    }
    
    @Override
    public void evict (@NonNull Object key) {
        cacheMap.remove(key);
    }
    
    @Override
    public void clear () {
        cacheMap.clear();
    }
}
