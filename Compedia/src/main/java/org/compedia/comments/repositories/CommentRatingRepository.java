package org.compedia.comments.repositories;

import org.compedia.comments.entities.CommentRating;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRatingRepository extends JpaRepository<CommentRating, Integer> {
    int countByCommentIdAndPositive (int commentId, boolean positive);
}
