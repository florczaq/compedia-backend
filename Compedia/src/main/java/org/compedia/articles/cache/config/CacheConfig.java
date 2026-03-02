package org.compedia.articles.cache.config;

import org.compedia.articles.cache.LRUCacheManager;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableCaching
@Configuration
public class CacheConfig {
    
    @Bean
    public CacheManager cacheManager () {
        return new LRUCacheManager(5);
    }
    
}
