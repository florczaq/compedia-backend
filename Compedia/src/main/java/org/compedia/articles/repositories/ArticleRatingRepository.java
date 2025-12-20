package org.compedia.articles.repositories;

import org.compedia.articles.entities.ArticleRating;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRatingRepository extends JpaRepository<ArticleRating, Integer> {
    int countByArticleIdAndPositive (String articleId, boolean rating);
}
