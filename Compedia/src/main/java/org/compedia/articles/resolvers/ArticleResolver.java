package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.services.ArticleService;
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
public class ArticleResolver {
    private final ArticleService service;
    private final CommentService commentService;
    
    @QueryMapping
    public List<Article> articles () {
        return service.getAllArticles();
    }
    
    @QueryMapping
    public Article article (@Argument String id)
      throws WrongArticleIdFormat, ArticleNotFoundException, MissingArgumentException {
        return service.getArticleById(id);
    }
    
    @SchemaMapping(typeName = "Article", field = "rating")
    public RatingDTO getRating (Article article) throws ArticleNotFoundException, WrongArticleIdFormat {
        return service.getRatingForArticle(String.valueOf(article.getId()));
    }
    
    @SchemaMapping(typeName = "Article", field = "comments")
    public List<Comment> getComments (Article article)
      throws WrongArticleIdFormat, MissingArgumentException, ArticleNotFoundException {
        return commentService.getCommentsForArticle(article.getId());
    }
    
}
