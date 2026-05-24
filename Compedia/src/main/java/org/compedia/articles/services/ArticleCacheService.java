package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleCacheService {
    private final ArticleRepository articleRepository;
    
    /**
     * Returns all content, served from the "all_articles" cache after the first call.
     *
     *
     * @return list of all content
     */
    @Cacheable(value = "all_articles", key = "'all'")
    public List<Article> getAllArticles () {
        return articleRepository.findAll();
    }
    
    @CacheEvict(value = "all_articles", allEntries = true)
    public void evictAllArticles () {
        // This method is intentionally left blank. The @CacheEvict annotation will handle the eviction of the cache entries.
    }

}

