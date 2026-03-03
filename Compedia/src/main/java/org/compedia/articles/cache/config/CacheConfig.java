package org.compedia.articles.cache.config;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.cache.LRUCacheManager;
import org.compedia.articles.entities.Article;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableCaching
@Configuration
public class CacheConfig {
    
    @Bean
    public CacheManager cacheManager () {
        LRUCacheManager cacheManager = new LRUCacheManager(5);
        cacheManager.newCache("articles", PagedArticlesDTO.class);
        cacheManager.newCache("article", Article.class);
        return cacheManager;
    }
    
}
