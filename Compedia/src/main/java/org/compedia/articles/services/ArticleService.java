package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.annotations.ValidArticle;
import org.compedia.articles.annotations.ValidArticleIdFormat;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.ArticleRating;
import org.compedia.articles.entities.Subject;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.generator.IdGenerator;
import org.compedia.articles.generator.enums.CHARACTERS;
import org.compedia.articles.mappers.ArticlesMapper;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.articles.repositories.SubjectRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.repositories.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final ArticleRatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    
    @Cacheable(value = "articles", key = "'page:' + #page + ':size:' + #size + ':sortBy:' + #sortBy + ':ascending:' + #ascending")
    public PagedArticlesDTO getAllArticles (int page, int size, String sortBy, Boolean ascending)
      throws IllegalArgumentCustomException {
        validatePaginationParameters(page, size);
        
        Page<Article> articlesPage = fetchArticlesWithSorting(page, size, sortBy, ascending);
        return ArticlesMapper.toPagedArticlesDTO(articlesPage);
    }
    
    @Cacheable(value = "article", key = "#articleId")
    public Article getArticleById (@NonNull @ValidArticle String articleId)
      throws EntityNotFoundException {
        return findArticleById(articleId);
    }
    
    public RatingDTO getRatingForArticle (@NonNull @ValidArticle String articleId) {
        int positive = ratingRepository.countByArticleIdAndPositive(articleId, true);
        int negative = ratingRepository.countByArticleIdAndPositive(articleId, false);
        return new RatingDTO(positive, negative);
    }
    
    @CacheEvict(value = "articles", allEntries = true)
    public String addArticle (String title, String content, String authorId, int subjectId, String complexity)
      throws EntityNotFoundException, MissingArgumentException {
        validateAddArticleParameters(title, content, authorId);
        
        User user = findUserById(authorId);
        Subject subject = findSubjectById(subjectId);
        String generatedId = generateUniqueArticleId();
        ArticleComplexity complexityValue = parseComplexity(complexity);
        
        articleRepository.save(
          new Article(generatedId, title, content, LocalDateTime.now(), user, complexityValue, subject));
        
        return generatedId;
    }
    
    @Transactional
    @Caching(evict = {
      @CacheEvict(value = "articles", allEntries = true), @CacheEvict(value = "article", key = "#articleId")
    })
    public boolean deleteArticle (@NonNull @ValidArticle String articleId) {
        try {
            articleRepository.deleteById(articleId);
            return true;
        } catch (InvalidDataAccessApiUsageException e) {
            log.error("Failed to delete article with id {} due to invalid data access usage.", articleId, e);
            return false;
        }
    }
    
    public String rateArticle (@NonNull @ValidArticle String articleId,
      @NonNull String userId,
      boolean positive
    ) throws EntityNotFoundException {
        
        var article = findArticleById(articleId);
        var user = findUserById(userId);
        
        ratingRepository.save(new ArticleRating(user, positive, article));
        
        return article.getId();
    }
    
    @Transactional
    @Caching(evict = {@CacheEvict(value = "articles", allEntries = true), @CacheEvict(value = "article", key = "#articleId")})
    public Article editArticle (@NonNull @ValidArticleIdFormat String articleId,
      String title,
      String content,
      String complexity
    ) throws EntityNotFoundException {
        var article = findArticleById(articleId);
        
        updateArticleFields(article, title, content, complexity);
        
        return articleRepository.save(article);
    }
    
    private void validatePaginationParameters (int page, int size) throws IllegalArgumentCustomException {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentCustomException(
              "Page must be non-negative and size must be a positive integer.");
        }
    }
    
    private Page<Article> fetchArticlesWithSorting (int page, int size, String sortBy, Boolean ascending)
      throws IllegalArgumentCustomException {
        try {
            // If sortBy is not provided, default to unsorted.
            Sort sort = Sort.unsorted();
            if (sortBy != null && !sortBy.isBlank()) {
                // Set default to true if sortBy is provided but ascending is null
                ascending = ascending == null || ascending;
                
                sort = ascending ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
            }
            
            return articleRepository.findAllArticles(PageRequest.of(page, size, sort));
        } catch (InvalidDataAccessApiUsageException e) {
            throw new IllegalArgumentCustomException(
              "Sorting parameter is invalid. Allowed values: id, title, datePosted, complexity.");
        }
    }
    
    private Article findArticleById (String articleId) throws EntityNotFoundException {
        return articleRepository
          .findById(articleId)
          .orElseThrow(() -> new EntityNotFoundException("[findArticleId] Article with id: [" + articleId + "] does not exist."));
    }
    
    private void validateAddArticleParameters (String title, String content, String authorId)
      throws MissingArgumentException {
        if (title == null || title.isBlank()) {
            throw new MissingArgumentException("Title argument is missing or blank");
        }
        if (content == null || content.isBlank()) {
            throw new MissingArgumentException("Content argument is missing or blank");
        }
        if (authorId == null || authorId.isBlank()) {
            throw new MissingArgumentException("Author ID argument is missing or blank");
        }
    }
    
    private User findUserById (String userId) throws EntityNotFoundException {
        return userRepository
          .findById(userId)
          .orElseThrow(() -> new EntityNotFoundException("User with provided ID not found"));
    }
    
    private Subject findSubjectById (int subjectId) throws EntityNotFoundException {
        return subjectRepository
          .findById(subjectId)
          .orElseThrow(() -> new EntityNotFoundException("Subject with provided ID not found"));
    }
    
    private String generateUniqueArticleId () {
        String generatedId;
        do generatedId = IdGenerator.generateId(6, CHARACTERS.ALL); while (articleRepository.existsArticleById(
          generatedId));
        return generatedId;
    }
    
    private ArticleComplexity parseComplexity (String complexity) throws MissingArgumentException {
        try {
            return ArticleComplexity.valueOf(complexity);
        } catch (IllegalArgumentException e) {
            throw new MissingArgumentException("Invalid complexity value provided");
        }
    }
    
    private void updateArticleFields (Article article, String title, String content, String complexity) {
        if (title != null && !title.isBlank()) {
            article.setTitle(title);
        }
        
        if (content != null && !content.isBlank()) {
            article.setContent(content);
        }
        
        if (complexity != null && !complexity.isBlank()) {
            try {
                article.setComplexity(ArticleComplexity.valueOf(complexity));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
