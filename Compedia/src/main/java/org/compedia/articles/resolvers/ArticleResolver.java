package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.services.ArticleService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ArticleResolver {
    private final ArticleService service;
    
    @QueryMapping
    public List<Article> articles(){
        return service.getAllArticles();
    }
    
    @QueryMapping
    public ArticleRatingDTO articleRating (@Argument String articleId) {
        return service.getRatingForArticle(articleId);
    }
    
}
