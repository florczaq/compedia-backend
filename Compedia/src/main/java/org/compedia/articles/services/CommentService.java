package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.CommentRatingRepository;
import org.compedia.articles.repositories.CommentRepository;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final CommentRatingRepository commentRatingRepository;
    private final ArticleService articleService;
    
    public List<Comment> getCommentsForArticle (String articleId)
      throws WrongArticleIdFormat, MissingArgumentException, ArticleNotFoundException {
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
    
}

