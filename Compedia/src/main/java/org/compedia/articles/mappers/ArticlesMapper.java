package org.compedia.articles.mappers;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

public class ArticlesMapper {

    private ArticlesMapper() {}

    // Mapper method to convert Page<Article> to PagedArticlesDTO
    public static PagedArticlesDTO toPagedArticlesDTO (Page<Article> articlesPage) {
        return new PagedArticlesDTO(
          articlesPage.getContent(), articlesPage.getNumber(), articlesPage.getSize(),
          articlesPage.getTotalElements(), articlesPage.getTotalPages()
        );
    }
    
    public static Page<Article> toPage (List<Article> articles, int page, int size) {
        int start = Math.min(page * size, articles.size());
        int end = Math.min(start + size, articles.size());
        List<Article> pageContent = articles.subList(start, end);
        
        return new PageImpl<>(pageContent, PageRequest.of(page, size), articles.size());
    }
}
