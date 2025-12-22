package org.compedia.articles.repositories;

import org.compedia.articles.entities.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Integer> {
    List<Comment> findByArticleId (String article_id);
    
    void deleteById (int id);
}
