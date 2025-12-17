package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.article.ArticleNotFoundException;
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
    
    public ArticleRatingDTO getRatingForArticle (String articleId) throws ArticleNotFoundException {
        if (!articleRepository.existsArticleById(articleId)) {
            throw new ArticleNotFoundException(
              String.format("Article with id: [%s] does not exists.", articleId), ErrorType.NOT_FOUND, 404);
        }
        
        int positive = ratingRepository.countByArticleIdAndRating(articleId, true);
        int negative = ratingRepository.countByArticleIdAndRating(articleId, false);
        return new ArticleRatingDTO(positive, negative);
    }
}
