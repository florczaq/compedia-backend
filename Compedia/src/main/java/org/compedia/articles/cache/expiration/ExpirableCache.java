package org.compedia.articles.cache.expiration;

public interface ExpirableCache {
    /**
     Evict expired entries from the cache. Implementations should define the logic to determine which entries are expired and remove them accordingly.
     **/
    void evictExpiredEntries();
}
