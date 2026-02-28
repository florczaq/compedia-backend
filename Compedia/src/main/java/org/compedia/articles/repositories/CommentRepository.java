package org.compedia.articles.repositories;

import org.compedia.articles.entities.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface CommentRepository extends JpaRepository<Comment, Integer> {
    @Query("select c from Comment c where c.article.id = :article_id")
    Page<Comment> findCommentsByArticleId (@Param("article_id") String article_id, Pageable page);
    
    @Query("select c from Comment c where c.article.id = :article_id order by " +
           "(select count(cr) from CommentRating cr where cr.comment.id = c.id and cr.positive = true) " +
           "desc")
    Page<Comment> findCommentsByArticleIdOrderByRatingAsc (@Param("article_id") String article_id, Pageable page);
    
    @Query("select c from Comment c where c.article.id = :article_id order by " +
           "(select count(cr) from CommentRating cr where cr.comment.id = c.id and cr.positive = true) " +
           "asc")
    Page<Comment> findCommentsByArticleIdOrderByRatingDesc (@Param("article_id") String article_id, Pageable page);
    
    void deleteById (int id);
}
