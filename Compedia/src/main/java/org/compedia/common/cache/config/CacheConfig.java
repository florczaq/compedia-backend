package org.compedia.common.cache.config;

import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.cache.LRUCacheManager;
import org.compedia.articles.entities.Article;
import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedList;

@EnableCaching
@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        LRUCacheManager cacheManager = new LRUCacheManager(6);

        cacheManager.newCache("all_articles", LinkedList.class, 1);
        cacheManager.newCache("article", Article.class, 20);
        cacheManager.newCache("comments", PagedCommentsDTO.class, 50);
        cacheManager.newCache("assets", byte[].class, 30);
        cacheManager.newCache("scienceArtMetadataCache", ScientificArticle.class, 20);
        cacheManager.newCache("scienceArtGraphCache", ScientificArticlesGraph.class, 5);

        return cacheManager;
    }

}
