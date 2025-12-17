package org.compedia.articles.repositories;

import org.compedia.articles.entities.Article;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRepository extends JpaRepository<Article, String> {
    boolean existsArticleById (String id);
}
