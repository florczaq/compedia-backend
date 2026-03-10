package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class CommentResolver {
    private final CommentService service;
    
    @QueryMapping
    public PagedCommentsDTO comments (
      @Argument String articleId,
      @Argument int page,
      @Argument int size,
      @Argument String sortBy, // Optional, defaults to unsorted
      @Argument Boolean ascending // Optional, defaults to true if sortBy is provided, otherwise ignored
    )
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        return service.getCommentsForArticle(articleId, page, size, sortBy, ascending);
    }
    
    @SchemaMapping(typeName = "Comment", field = "rating")
    public RatingDTO getRating (Comment comment) {
        return service.getCommentRating(comment.getId());
    }
    
    @MutationMapping
    public Comment addComment (
      @Argument String articleId,
      @Argument String content,
      @Argument String userId,
      @Argument Integer parentCommentId // Optional, for replies
    ) throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        return service.addCommentToArticle(articleId, content, userId, parentCommentId);
    }
    
    @MutationMapping
    public boolean deleteComment (@Argument int commentId) throws EntityNotFoundException {
        return service.deleteComment(commentId);
    }
    
    @MutationMapping
    public int rateComment (
      @Argument int commentId,
      @Argument String userId,
      @Argument boolean positive
    ) throws EntityNotFoundException {
        return service.rateComment(commentId, userId, positive);
    }
    
    @MutationMapping
    public Comment editComment (
      @Argument int commentId,
      @Argument String newContent
    ) throws EntityNotFoundException, MissingArgumentException {
        return service.editComment(commentId, newContent);
    }
    
}
