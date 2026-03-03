package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.services.ArticleService;
import org.compedia.articles.services.CommentService;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Objects;

@Controller
@RequiredArgsConstructor
public class ArticleResolver {
    private final ArticleService service;
    private final CommentService commentService;
    private final ArticleService articleService;
    private final CacheManager cacheManager;
    
    //TODO add search by title and content, filter by complexity and subject
    @QueryMapping
    public PagedArticlesDTO articles (
      @Argument int page,
      @Argument int size,
      @Argument String sortBy, // Optional, defaults to unsorted
      @Argument Boolean ascending // Optional, defaults to true if sortBy is provided, otherwise ignored
    ) throws IllegalArgumentCustomException {
        return service.getAllArticles(page, size, sortBy, ascending);
    }
    
    @QueryMapping
    @Cacheable(value = "articles", key = "#id")
    public Article article (@Argument String id)
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException {
        return service.getArticleById(id);
    }
    
    @QueryMapping
    public List<ArticleComplexity> complexities () {
        return List.of(ArticleComplexity.values());
    }
    
    @SchemaMapping(typeName = "Article", field = "rating")
    public RatingDTO getRating (Article article)
      throws WrongArticleIdFormat, EntityNotFoundException {
        return service.getRatingForArticle(String.valueOf(article.getId()));
    }
    
    @SchemaMapping(typeName = "Article", field = "comments")
    public PagedCommentsDTO getComments (
      Article article, @Argument int page, @Argument int size, @Argument String sortBy,
      @Argument Boolean ascending
    )
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        return commentService.getCommentsForArticle(article.getId(), page, size, sortBy, ascending);
    }
    
    @MutationMapping
    public String addArticle (
      @Argument String title,
      @Argument String content,
      @Argument String authorId,
      @Argument int subjectId,
      @Argument String complexity
    ) throws MissingArgumentException, EntityNotFoundException {
        return articleService.addArticle(title, content, authorId, subjectId, complexity);
    }
    
    @MutationMapping
    public boolean deleteArticle (@Argument String articleId)
      throws WrongArticleIdFormat, EntityNotFoundException {
        Objects.requireNonNull(cacheManager.getCache("articles")).evict(articleId);
        return service.deleteArticle(articleId);
    }
    
    @MutationMapping
    public String rateArticle (
      @Argument String articleId,
      @Argument String userId,
      @Argument boolean positive
    ) throws WrongArticleIdFormat, EntityNotFoundException {
        return service.rateArticle(articleId, userId, positive);
    }
    
    @MutationMapping
    public Article editArticle (
      @Argument String articleId,
      @Argument String title,
      @Argument String content,
      @Argument String complexity
    ) throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException {
        var cachedArticle = Objects.requireNonNull(cacheManager.getCache("articles")).get(articleId, Article.class);
        if (cachedArticle != null) {
            Objects.requireNonNull(cacheManager.getCache("articles")).evict(articleId);
            Objects.requireNonNull(cacheManager.getCache("articles")).put(articleId, cachedArticle);
        }
        return service.editArticle(articleId, title, content, complexity);
    }
    
}
