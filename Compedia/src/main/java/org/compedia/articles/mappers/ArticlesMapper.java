package org.compedia.articles.mappers;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.springframework.data.domain.Page;

public class ArticlesMapper {
    // Mapper method to convert Page<Article> to PagedArticlesDTO
    public static PagedArticlesDTO toPagedArticlesDTO (Page<Article> articlesPage) {
        return new PagedArticlesDTO(
          articlesPage.getContent(), articlesPage.getNumber(), articlesPage.getSize(),
          articlesPage.getTotalElements(), articlesPage.getTotalPages()
        );
    }
}
