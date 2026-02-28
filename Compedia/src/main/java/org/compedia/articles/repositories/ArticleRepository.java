package org.compedia.articles.repositories;

import org.compedia.articles.entities.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ArticleRepository extends JpaRepository<Article, String> {
    boolean existsArticleById (String id);
    
    @Query("SELECT a FROM Article a")
    Page<Article> findAllArticles (Pageable pageable);
}
