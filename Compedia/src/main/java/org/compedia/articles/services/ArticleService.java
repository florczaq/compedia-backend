package org.compedia.articles.services;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.DTO.ArticleRatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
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
    
    public ArticleRatingDTO getRatingForArticle (String articleId) {
        int positive = ratingRepository.countByArticleIdAndRating(articleId, true);
        int negative = ratingRepository.countByArticleIdAndRating(articleId, false);
        return new ArticleRatingDTO(positive, negative);
    }
}
