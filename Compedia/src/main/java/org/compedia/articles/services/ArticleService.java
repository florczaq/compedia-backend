package org.compedia.articles.services;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final ArticleRatingRepository ratingRepository;
    
    public List<Article> getAllArticles () {
        return articleRepository.findAll();
    }
    
    public ArticleRatingDTO getRatingForArticle (@NonNull String articleId)
      throws ArticleNotFoundException, WrongArticleIdFormat {
        this.validateArticleId(articleId);
        this.articleExistsCheck(articleId);
        
        int positive = ratingRepository.countByArticleIdAndRating(articleId, true);
        int negative = ratingRepository.countByArticleIdAndRating(articleId, false);
        return new ArticleRatingDTO(positive, negative);
    }
    
    public void validateArticleId (@NonNull String id) throws WrongArticleIdFormat {
        if (!id.matches("^[A-Za-z0-9]{6}$")) {
            throw new WrongArticleIdFormat(
              "Wrong article ID format. Expected format: 6 alphanumeric characters (A-Z, a-z, 0-9).",
              ErrorType.BAD_REQUEST, 400
            );
        }
    }
    
    public void articleExistsCheck (@NonNull String articleId) throws ArticleNotFoundException {
        if (!articleRepository.existsArticleById(articleId)) {
            throw new ArticleNotFoundException(
              String.format("Article with id: [%s] does not exists.", articleId), ErrorType.NOT_FOUND, 404);
        }
    }
    
    
}
