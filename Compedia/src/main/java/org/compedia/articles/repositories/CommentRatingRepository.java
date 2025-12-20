package org.compedia.articles.repositories;

import org.compedia.articles.entities.CommentRating;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRatingRepository extends JpaRepository<CommentRating, Integer> {
    int countByCommentIdAndPositive (int commentId, boolean positive);
}
