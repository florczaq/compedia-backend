package org.compedia.comments.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.comments.entities.Comment;
import org.compedia.comments.services.CommentService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class CommentResolver {
    private final CommentService service;

    @QueryMapping
    public PagedCommentsDTO comments(
        @Argument String articleId,
        @Argument int page,
        @Argument int size,
        @Argument String sortBy, // Optional, defaults to unsorted
        @Argument Boolean ascending // Optional, defaults to true if sortBy is provided, otherwise ignored
    )
        throws IllegalArgumentCustomException {
        return service.getCommentsForArticle(articleId, page, size, sortBy, ascending);
    }

    @SchemaMapping(typeName = "Comment", field = "rating")
    public RatingDTO getRating(Comment comment) {
        return service.getCommentRating(comment.getId());
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public Comment addComment(
        @Argument String articleId,
        @Argument String content,
        @Argument Integer parentCommentId, // Optional, for replies
        Authentication authentication
    ) throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        String userId = authentication.getName();
        return service.addCommentToArticle(articleId, content, userId, parentCommentId);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean deleteComment(@Argument int commentId, Authentication authentication)
        throws EntityNotFoundException, ForbiddenOperationException {
        return service.deleteComment(commentId, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public int rateComment(
        @Argument int commentId,
        @Argument boolean positive,
        Authentication authentication
    ) throws EntityNotFoundException {
        var userId = authentication.getName();
        return service.rateComment(commentId, userId, positive);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public int unrateComment(@Argument int commentId, Authentication authentication)
        throws EntityNotFoundException {
        return service.unrateComment(commentId, authentication.getName());
    }

    @SchemaMapping(typeName = "Comment", field = "myVote")
    public Boolean getMyVote(Comment comment, Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return null;
        return service.getMyVote(comment.getId(), authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public Comment editComment(
        @Argument int commentId,
        @Argument String newContent,
        Authentication authentication
    ) throws EntityNotFoundException, MissingArgumentException, ForbiddenOperationException {
        return service.editComment(commentId, newContent, authentication.getName());
    }

}
