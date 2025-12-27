package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.entities.CommentRating;
import org.compedia.articles.repositories.CommentRatingRepository;
import org.compedia.articles.repositories.CommentRepository;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.repositories.UserRepository;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final CommentRatingRepository commentRatingRepository;
    private final ArticleService articleService;
    private final UserRepository userRepository;
    
    public List<Comment> getCommentsForArticle (String articleId)
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException {
        if (articleId == null || articleId.isEmpty()) {
            throw new MissingArgumentException("articleId argument is required", ErrorType.BAD_REQUEST, 422);
        }
        
        articleService.validateArticleId(articleId);
        articleService.validateArticlePresence(articleId);
        
        return commentRepository.findByArticleId(articleId);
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
