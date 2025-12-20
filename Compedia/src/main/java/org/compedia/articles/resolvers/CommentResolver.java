package org.compedia.articles.resolvers;


import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CommentResolver {
    private final CommentService commentService;
    
    @QueryMapping
    public List<Comment> comments (@Argument String articleId) throws WrongArticleIdFormat {
        return commentService.getCommentsForArticle(articleId);
    }
    
}
