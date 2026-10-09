package org.compedia.comments.repositories;

import org.compedia.comments.entities.CommentRating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommentRatingRepository extends JpaRepository<CommentRating, Integer> {
    int countByCommentIdAndPositive (int commentId, boolean positive);
    
    Optional<CommentRating> findByUserIdAndCommentId (String userId, int commentId);
    
    void deleteByUserIdAndCommentId (String userId, int commentId);
}
