package org.compedia.articles.resolvers;


import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CommentResolver {
    private final CommentService service;
    
    @QueryMapping
    public List<Comment> comments (@Argument String articleId)
      throws WrongArticleIdFormat, MissingArgumentException, ArticleNotFoundException {
        return service.getCommentsForArticle(articleId);
    }
    
    @SchemaMapping(typeName = "Comment", field = "rating")
    public RatingDTO getRating (Comment comment) {
        return service.getCommentRating(comment.getId());
    }
    
}
