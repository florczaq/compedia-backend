package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.entities.CommentRating;
import org.compedia.articles.mappers.CommentsMapper;
import org.compedia.articles.repositories.CommentRatingRepository;
import org.compedia.articles.repositories.CommentRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.repositories.UserRepository;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final CommentRatingRepository commentRatingRepository;
    private final ArticleService articleService;
    private final UserRepository userRepository;
    
    public PagedCommentsDTO getCommentsForArticle (
      String articleId, int page, int size, String sortBy, Boolean ascending)
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentCustomException(
              "Page must be non-negative and size must be a positive integer.");
        }
        
        // Validate article ID presence
        if (articleId == null || articleId.isEmpty()) {
            throw new MissingArgumentException("articleId argument is required", ErrorType.BAD_REQUEST, 422);
        }
        
        // Validate article ID format and existence
        articleService.validateArticleId(articleId);
        articleService.validateArticlePresence(articleId);
        
        Page<Comment> result;
        
        try {
            // If sortBy is not provided, default to unsorted.
            if (sortBy == null || sortBy.isBlank()) {
                Pageable pageable = PageRequest.of(page, size);
                result = commentRepository.findCommentsByArticleId(articleId, pageable);
                return CommentsMapper.toPagedComments(result);
            }
            
            ascending = ascending == null || ascending; // Set default to true if sortBy is provided but ascending is null
            
            // Special handling for sorting by rating, as it is not a direct field of Comment entity
            if ("rating".equalsIgnoreCase(sortBy)) {
                Pageable pageable = PageRequest.of(page, size);
                result = ascending
                         ? commentRepository.findCommentsByArticleIdOrderByRatingAsc(articleId, pageable)
                         : commentRepository.findCommentsByArticleIdOrderByRatingDesc(articleId, pageable);
                return CommentsMapper.toPagedComments(result);
            }
            
            // For other fields
            Pageable commentsPageable = PageRequest.of(
              page, size,
              ascending
              ? Sort.by(sortBy).ascending()
              : Sort.by(sortBy).descending()
            );
            result = commentRepository.findCommentsByArticleId(articleId, commentsPageable);
            
        } catch (InvalidDataAccessApiUsageException e) {
            throw new IllegalArgumentCustomException(
              "Sorting parameter is invalid. Allowed values: id, content, datePosted, editedAt, rating.");
        }
        
        return CommentsMapper.toPagedComments(result);
    }
    
    public RatingDTO getCommentRating (int commentId) {
        int positive = commentRatingRepository.countByCommentIdAndPositive(commentId, true);
        int negative = commentRatingRepository.countByCommentIdAndPositive(commentId, false);
        return new RatingDTO(positive, negative);
    }
    
    @Transactional
    public boolean deleteComment (int commentId) throws EntityNotFoundException {
        if (!commentRepository.existsById(commentId)) {
            throw new EntityNotFoundException("Comment not found");
        }
        
        try {
            commentRepository.deleteById(commentId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    @Transactional
    public int addCommentToArticle (String articleId, String content, String userId)
      throws WrongArticleIdFormat, EntityNotFoundException, MissingArgumentException {
        if (articleId == null || articleId.isEmpty()) {
            throw new MissingArgumentException("articleId argument is required");
        }
        
        if (content == null || content.isEmpty()) {
            throw new MissingArgumentException("content argument is required");
        }
        
        if (userId == null || userId.isEmpty()) {
            throw new MissingArgumentException("userId argument is required");
        }
        
        var article = articleService.getArticleById(articleId);
        var user = userRepository
          .findById(userId)
          .orElseThrow(() -> new EntityNotFoundException("User with id " + userId + " not found"));
        
        Comment comment = new Comment(content, user, article);
        return commentRepository.save(comment).getId();
    }
    
    @Transactional
    public int rateComment (int commentId, String userId, boolean positive) throws EntityNotFoundException {
        if (!commentRepository.existsById(commentId)) {
            throw new EntityNotFoundException("Comment with provided ID not found");
        }
        
        var user = userRepository
          .findById(userId)
          .orElseThrow(() -> new EntityNotFoundException("User with id " + userId + " not found"));
        
        var comment = commentRepository.findById(commentId)
          .orElseThrow(() -> new EntityNotFoundException("Comment with provided ID not found"));
        
        commentRatingRepository.save(new CommentRating(user, positive, comment));
        
        return commentId;
    }
    
    @Transactional
    public Comment editComment (int commentId, String newContent)
      throws EntityNotFoundException, MissingArgumentException {
        if (newContent == null || newContent.isBlank()) {
            throw new MissingArgumentException("New content for the comment cannot be null or empty");
        }
        
        var comment = commentRepository
          .findById(commentId)
          .orElseThrow(() -> new EntityNotFoundException("Comment with provided ID not found"));
        
        comment.setContent(newContent);
        comment.setEditedAt(LocalDateTime.now());
        
        return commentRepository.save(comment);
    }
}
