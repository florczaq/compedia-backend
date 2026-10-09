package org.compedia.articles.repositories;

import org.compedia.articles.entities.ArticleRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ArticleRatingRepository extends JpaRepository<ArticleRating, Integer> {
    int countByArticleIdAndPositive (String articleId, boolean rating);
    
    Optional<ArticleRating> findByUserIdAndArticleId (String userId, String articleId);
    
    void deleteByUserIdAndArticleId (String userId, String articleId);
    
    /** Rows of {articleId, positiveCount, negativeCount} for every rated article. */
    @Query("""
        SELECT r.article.id,
               SUM(CASE WHEN r.positive = true THEN 1 ELSE 0 END),
               SUM(CASE WHEN r.positive = true THEN 0 ELSE 1 END)
        FROM ArticleRating r GROUP BY r.article.id
        """)
    List<Object[]> countRatingsPerArticle ();
}
