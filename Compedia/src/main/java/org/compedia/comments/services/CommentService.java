package org.compedia.comments.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.common.annotations.ValidArticle;
import org.compedia.comments.entities.Comment;
import org.compedia.comments.entities.CommentRating;
import org.compedia.comments.mappers.CommentsMapper;
import org.compedia.comments.repositories.CommentRatingRepository;
import org.compedia.comments.repositories.CommentRepository;
import org.compedia.articles.services.ArticleService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.compedia.users.repositories.UserRepository;
import org.compedia.users.entities.User;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedList;

@Service
@Validated
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final CommentRatingRepository commentRatingRepository;
    private final ArticleService articleService;
    private final UserRepository userRepository;
    private final CacheManager cacheManager;
    
    @Cacheable(value = "comments",
      key = "#articleId + '-' + #page + '-' + #size + '-' + #sortBy + '-' + #ascending")
    public PagedCommentsDTO getCommentsForArticle (
      @ValidArticle String articleId,
      int page,
      int size,
      String sortBy,
      Boolean ascending
    )
      throws IllegalArgumentCustomException {
        validatePaginationParameters(page, size);
        
        Page<Comment> result = fetchCommentsByArticleWithSorting(articleId, page, size, sortBy, ascending);
        return CommentsMapper.toPagedComments(result);
    }
    
    public RatingDTO getCommentRating (int commentId) {
        int positive = commentRatingRepository.countByCommentIdAndPositive(commentId, true);
        int negative = commentRatingRepository.countByCommentIdAndPositive(commentId, false);
        return new RatingDTO(positive, negative);
    }
    
    @Transactional
    public boolean deleteComment (int commentId, String requesterUserId)
      throws EntityNotFoundException, ForbiddenOperationException {
        var comment = findCommentById(commentId);
        String authorId = comment.getUser() != null ? comment.getUser().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the comment author can delete this comment");
        }
        String articleId = comment.getArticle().getId();
        
        try {
            commentRepository.deleteById(commentId);
            evictCommentCacheForArticle(articleId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    @Transactional
    @CacheEvict(value = "comments", key = "#articleId")
    public Comment addCommentToArticle (
      @ValidArticle String articleId,
      String content,
      String userId,
      Integer parentCommentId
    )
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        validateAddCommentParameters(articleId, content, userId, parentCommentId);
        
        var article = articleService.getArticleById(articleId);
        var user = findUserById(userId);
        
        Comment comment = new Comment(
          content, user, article,
          parentCommentId != null ? findCommentById(parentCommentId) : null
        );
        var savedComment = commentRepository.save(comment);
        
        evictCommentCacheForArticle(articleId);
        return savedComment;
    }
    
    // Not @Transactional: a failed insert would mark an outer transaction rollback-only and the retry below would fail too
    public int rateComment (int commentId, String userId, boolean positive) throws EntityNotFoundException {
        validateCommentExists(commentId);

        var user = findUserById(userId);
        var comment = findCommentById(commentId);

        commentRatingRepository.findByUserIdAndCommentId(userId, commentId).ifPresentOrElse(
          existing -> updateRating(existing, positive),
          () -> {
              try {
                  commentRatingRepository.save(new CommentRating(user, positive, comment));
              } catch (DataIntegrityViolationException e) {
                  // The same user voted at the same moment (unique user/comment constraint): treat it as an update
                  commentRatingRepository.findByUserIdAndCommentId(userId, commentId)
                    .ifPresentOrElse(existing -> updateRating(existing, positive), () -> { throw e; });
              }
          }
        );

        return commentId;
    }

    private void updateRating (CommentRating existing, boolean positive) {
        existing.setPositive(positive);
        commentRatingRepository.save(existing);
    }
    
    @Transactional
    public int unrateComment (int commentId, String userId) throws EntityNotFoundException {
        validateCommentExists(commentId);
        commentRatingRepository.deleteByUserIdAndCommentId(userId, commentId);
        return commentId;
    }
    
    /** The user's vote on a comment: true = up, false = down, null = no vote. */
    public Boolean getMyVote (int commentId, String userId) {
        return commentRatingRepository.findByUserIdAndCommentId(userId, commentId)
          .map(CommentRating::isPositive)
          .orElse(null);
    }
    
    @Transactional
    public Comment editComment (int commentId, String newContent, String requesterUserId)
      throws EntityNotFoundException, MissingArgumentException, ForbiddenOperationException {
        validateCommentContent(newContent);
        
        var comment = findCommentById(commentId);
        String authorId = comment.getUser() != null ? comment.getUser().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the comment author can edit this comment");
        }
        String articleId = comment.getArticle().getId();
        
        comment.setContent(newContent);
        comment.setEditedAt(LocalDateTime.now());
        
        Comment savedComment = commentRepository.save(comment);
        evictCommentCacheForArticle(articleId);
        
        return savedComment;
    }
    
    private void validatePaginationParameters (int page, int size) throws IllegalArgumentCustomException {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentCustomException(
              "Page must be non-negative and size must be a positive integer.");
        }
    }
    
    
    private Page<Comment> fetchCommentsByArticleWithSorting (
      String articleId, int page, int size, String sortBy, Boolean ascending)
      throws IllegalArgumentCustomException {
        try {
            // If sortBy is not provided, default to unsorted.
            if (sortBy == null || sortBy.isBlank()) {
                Pageable pageable = PageRequest.of(page, size);
                return commentRepository.findCommentsByArticleId(articleId, pageable);
            }
            
            ascending = ascending == null || ascending; // Set default to true if sortBy is provided but ascending is null
            
            // Special handling for sorting by rating, as it is not a direct field of Comment entity
            if ("rating".equalsIgnoreCase(sortBy)) {
                return fetchCommentsSortedByRating(articleId, page, size, ascending);
            }
            
            // For other fields
            return fetchCommentsSortedByField(articleId, page, size, sortBy, ascending);
            
        } catch (InvalidDataAccessApiUsageException e) {
            throw new IllegalArgumentCustomException(
              "Sorting parameter is invalid. Allowed values: id, content, datePosted, editedAt, rating.");
        }
    }
    
    private Page<Comment> fetchCommentsSortedByRating (
      String articleId, int page, int size, boolean ascending) {
        Pageable pageable = PageRequest.of(page, size);
        return ascending
               ? commentRepository.findCommentsByArticleIdOrderByRatingAsc(articleId, pageable)
               : commentRepository.findCommentsByArticleIdOrderByRatingDesc(articleId, pageable);
    }
    
    private Page<Comment> fetchCommentsSortedByField (
      String articleId, int page, int size, String sortBy, boolean ascending) {
        Pageable commentsPageable = PageRequest.of(
          page, size,
          ascending
          ? Sort.by(sortBy).ascending()
          : Sort.by(sortBy).descending()
        );
        return commentRepository.findCommentsByArticleId(articleId, commentsPageable);
    }
    
    private void validateAddCommentParameters (String articleId,
      String content,
      String userId,
      Integer parentCommentId
    )
      throws MissingArgumentException, IllegalArgumentCustomException {
        if (articleId == null || articleId.isEmpty()) {
            throw new MissingArgumentException("articleId argument is required");
        }
        if (parentCommentId != null && !commentRepository.existsById(parentCommentId)) {
            throw new IllegalArgumentCustomException("Parent comment with provided ID does not exist");
        }
        if (content == null || content.isEmpty()) {
            throw new MissingArgumentException("content argument is required");
        }
        if (userId == null || userId.isEmpty()) {
            throw new MissingArgumentException("userId argument is required");
        }
    }
    
    private void validateCommentContent (String content) throws MissingArgumentException {
        if (content == null || content.isBlank()) {
            throw new MissingArgumentException("New content for the comment cannot be null or empty");
        }
    }
    
    private void validateCommentExists (int commentId) throws EntityNotFoundException {
        if (!commentRepository.existsById(commentId)) {
            throw new EntityNotFoundException("Comment with provided ID not found");
        }
    }
    
    private User findUserById (String userId)
      throws EntityNotFoundException {
        return userRepository
          .findById(userId)
          .orElseThrow(() -> new EntityNotFoundException("User with id " + userId + " not found"));
    }
    
    private Comment findCommentById (int commentId) throws EntityNotFoundException {
        return commentRepository
          .findById(commentId)
          .orElseThrow(() -> new EntityNotFoundException("Comment with provided ID not found"));
    }

    private void evictCommentCacheForArticle (String articleId) {
        var cache = cacheManager.getCache("comments");
        if (cache == null) {
            throw new IllegalStateException("Comments cache not found in cache manager.");
        }
        Object nativeCache = cache.getNativeCache();
        if (nativeCache instanceof LinkedHashMap<?, ?>) {
            LinkedList<Object> keysToEvict = new LinkedList<>();
            for (Object key : ((LinkedHashMap<?, ?>) cache.getNativeCache()).keySet()) {
                if (key instanceof String keyStr && keyStr.startsWith(articleId + "-")) {
                    keysToEvict.add(key);
                }
            }
            keysToEvict.forEach(cache::evict);
        }
    }
}
