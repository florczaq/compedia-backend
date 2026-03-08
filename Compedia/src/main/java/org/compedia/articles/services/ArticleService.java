package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.cache.ArticleCacheService;
import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.annotations.ValidArticle;
import org.compedia.articles.annotations.ValidArticleIdFormat;
import org.compedia.articles.annotations.ValidComplexity;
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
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final ArticleRatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final ArticleCacheService articleCacheService;
    
    /**
     * Retrieves a paginated list of content based on the provided search criteria, pagination parameters,
     * sorting options, and filters for subject and complexity. The method validates input parameters and handles
     * potential exceptions related to invalid arguments.
     *
     * @param search           (Optional) A search string to filter content by title or content (case-insensitive,
     *                         matches if either title or content contains the search string; if not provided or blank, no search filtering will be applied)
     * @param page             The page number to retrieve (0-based index, must be non-negative)
     * @param size             The number of content per page (must be a positive integer)
     * @param sortBy           (Optional) The field to sort by (allowed values: id, title, datePosted, complexity;
     *                         if not provided or blank, results will be returned in unsorted order)
     * @param ascending        (Optional) Whether to sort in ascending order (true) or descending order (false);
     *                         if sortBy is provided but ascending is null, defaults to true;
     *                         if sortBy is not provided, this parameter is ignored
     * @param subjectFilter    (Optional) A filter to include only content associated with a specific subject
     *                         name (case-sensitive, must correspond to an existing subject name;
     *                         if not provided or blank, no filtering by subject will be applied)
     * @param complexityFilter (Optional) A filter to include only content with a specific complexity level
     *                         (must be a valid complexity value; if not provided or blank,
     *                         no filtering by complexity will be applied)
     * @return A PagedArticlesDTO containing the list of content matching the search criteria and filters,
     * along with pagination information
     * @throws IllegalArgumentCustomException If any of the provided arguments are invalid
     *                                        (e.g., negative page number, non-positive size, invalid sortBy value,
     *                                        invalid complexity filter, or subject filter that does not
     *                                        correspond to an existing subject)
     */
    public PagedArticlesDTO getAllArticles (
      String search,
      int page,
      int size,
      String sortBy,
      Boolean ascending,
      String subjectFilter,
      @ValidComplexity(allowNull = true, allowBlank = true)
      String complexityFilter
    ) throws IllegalArgumentCustomException {
        ArticleComplexity complexity;
        Subject subject;
        
        if (complexityFilter != null && !complexityFilter.isBlank()) {
            complexity = ArticleComplexity.valueOf(complexityFilter);
        } else {
            complexity = null;
        }
        
        if (subjectFilter != null && !subjectFilter.isBlank()) {
            subject = subjectRepository
              .findByName(subjectFilter)
              .orElseThrow(() -> new IllegalArgumentCustomException("Subject filter is invalid"));
        } else {
            subject = null;
        }
        
        List<Article> articles = articleCacheService.getAllArticles();
        
        articles = articles.stream()
          .filter(article -> {
              boolean matchesSearch = search == null || search.isBlank() ||
                article.getTitle().toLowerCase().contains(search.toLowerCase()) ||
                article.getContent().toLowerCase().contains(search.toLowerCase());
              boolean matchesSubject = subject == null || article.getSubject().equals(subject);
              boolean matchesComplexity = complexity == null || article.getComplexity() == complexity;
              
              return matchesSearch && matchesSubject && matchesComplexity;
          }).toList();
        articles = sortArticles(articles, sortBy, ascending);
        
        return ArticlesMapper.toPagedArticlesDTO(ArticlesMapper.toPage(articles, page, size));
    }
    
    /**
     * Retrieves an article by its ID. The result is cached to improve performance for subsequent requests with the same ID.
     *
     * @param articleId The ID of the article to retrieve (must be a valid article ID)
     * @return The Article object corresponding to the provided ID
     * @throws EntityNotFoundException If no article with the provided ID exists
     */
    @Cacheable(value = "article", key = "#articleId")
    public Article getArticleById (@NonNull @ValidArticle String articleId)
      throws EntityNotFoundException {
        return findArticleById(articleId);
    }
    
    
    /**
     * Calculates the positive and negative ratings for a given article by counting the corresponding entries in the ArticleRating repository.
     *
     * @param articleId The ID of the article for which to retrieve the ratings (must be a valid article ID)
     * @return A RatingDTO containing the counts of positive and negative ratings for the specified article
     */
    public RatingDTO getRatingForArticle (@NonNull @ValidArticle String articleId) {
        int positive = ratingRepository.countByArticleIdAndPositive(articleId, true);
        int negative = ratingRepository.countByArticleIdAndPositive(articleId, false);
        return new RatingDTO(positive, negative);
    }
    
    /**
     * Adds a new article to the repository with the provided parameters. Validates input parameters and handles potential exceptions.
     *
     * @param title      The title of the article (must be non-null and non-blank)
     * @param content    The content of the article (must be non-null and non-blank)
     * @param authorId   The ID of the author creating the article (must be non-null and non-blank, and must correspond to an existing user)
     * @param subjectId  The ID of the subject associated with the article (must correspond to an existing subject)
     * @param complexity The complexity level of the article (must be a valid complexity value)
     * @return The generated unique ID of the newly created article
     * @throws MissingArgumentException If any required argument is missing or blank
     * @throws EntityNotFoundException  If the authorId does not correspond to an existing user or if the subjectId does not correspond to an existing subject
     */
    @CacheEvict(value = "article", allEntries = true)
    public String addArticle (String title,
      String content,
      String authorId,
      int subjectId,
      @ValidComplexity String complexity
    )
      throws EntityNotFoundException, MissingArgumentException {
        validateAddArticleParameters(title, content, authorId);
        
        User user = findUserById(authorId);
        Subject subject = findSubjectById(subjectId);
        String generatedId = generateUniqueArticleId();
        ArticleComplexity complexityValue = ArticleComplexity.valueOf(complexity.toUpperCase());
        
        articleRepository.save(
          new Article(generatedId, title, content, LocalDateTime.now(), user, complexityValue, subject)
        );
        
        articleCacheService.evictAllArticles();
        return generatedId;
    }
    
    /**
     * Deletes an article by its ID. Evicts the article from cache and handles potential exceptions during deletion.
     *
     * @param articleId The ID of the article to delete (must be a valid article ID)
     * @return true if deletion was successful, false if an exception occurred
     */
    @Transactional
    @CacheEvict(value = "article", key = "#articleId")
    public boolean deleteArticle (@NonNull @ValidArticle String articleId) {
        try {
            articleRepository.deleteById(articleId);
            articleCacheService.evictAllArticles();
            return true;
        } catch (InvalidDataAccessApiUsageException e) {
            log.error("Failed to delete article with id {} due to invalid data access usage.", articleId, e);
            return false;
        }
    }
    
    
    /**
     * Edits an existing article's title, content, and complexity based on the provided parameters.
     * Only non-null and non-blank values will be used to update the article.
     *
     * @param articleId  The ID of the article to edit (must be a valid article ID)
     * @param title      The new title for the article (optional)
     * @param content    The new content for the article (optional)
     * @param complexity The new complexity level for the article (optional, must be a valid complexity value)
     * @return The updated Article object after saving changes to the repository
     * @throws EntityNotFoundException If no article with the provided ID exists
     */
    //todo move into annotation and validate before method execution, also for addArticle method
    @Transactional
    @CacheEvict(value = "article", key = "#articleId")
    public Article editArticle (@NonNull @ValidArticleIdFormat String articleId,
      String title,
      String content,
      @ValidComplexity(allowNull = true) String complexity
    ) throws EntityNotFoundException {
        var article = findArticleById(articleId);
        
        updateArticleFields(article, title, content, complexity.toUpperCase());
        
        articleCacheService.evictAllArticles();
        return articleRepository.save(article);
    }
    
    
    /**
     * Allows a user to rate an article positively or negatively.
     *
     * @param articleId The ID of the article to be rated (must be a valid article ID)
     * @param userId    The ID of the user providing the rating (must be a valid user ID)
     * @param positive  A boolean indicating whether the rating is positive (true) or negative (false)
     * @return The ID of the rated article
     * @throws EntityNotFoundException If either the article or user with the provided IDs does not exist
     */
    public String rateArticle (@NonNull @ValidArticle String articleId,
      @NonNull String userId,
      boolean positive
    ) throws EntityNotFoundException {
        
        var article = findArticleById(articleId);
        var user = findUserById(userId);
        
        ratingRepository.save(new ArticleRating(user, positive, article));
        
        return article.getId();
    }
    
    /**
     * Retrieves an article by its ID, throwing an exception if not found.
     *
     * @param articleId The ID of the article to retrieve
     * @return The Article object corresponding to the provided ID
     * @throws EntityNotFoundException If no article with the provided ID exists
     */
    private Article findArticleById (String articleId) throws EntityNotFoundException {
        return articleRepository
          .findById(articleId)
          .orElseThrow(() -> new EntityNotFoundException(
            "[findArticleId] Article with id: [" + articleId + "] does not exist."));
    }
    
    //todo move to annotation and validate before method execution, also for editArticle method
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
    
    //todo move to user service when created
    private User findUserById (String userId) throws EntityNotFoundException {
        return userRepository
          .findById(userId)
          .orElseThrow(() -> new EntityNotFoundException("User with provided ID not found"));
    }
    
    //todo move to subject service when created
    private Subject findSubjectById (int subjectId) throws EntityNotFoundException {
        return subjectRepository
          .findById(subjectId)
          .orElseThrow(() -> new EntityNotFoundException("Subject with provided ID not found"));
    }
    
    //todo move to annotation
    private String generateUniqueArticleId () {
        String generatedId;
        do generatedId = IdGenerator.generateId(6, CHARACTERS.ALL);
        while (articleRepository.existsArticleById(
          generatedId));
        return generatedId;
    }
    
    /**
     * Updates the fields of an article based on the provided parameters.
     * Only non-null and non-blank values will be used to update the article.
     *
     * @param article    The article to update
     * @param title      The new title for the article (optional)
     * @param content    The new content for the article (optional)
     * @param complexity The new complexity level for the article (optional)
     */
    // todo move into annotation and validate before method execution, also for addArticle method
    private void updateArticleFields (Article article,
      String title,
      String content,
      @ValidComplexity String complexity
    ) {
        if (title != null && !title.isBlank()) {
            article.setTitle(title);
        }
        
        if (content != null && !content.isBlank()) {
            article.setContent(content);
        }
        if (complexity != null && !complexity.isBlank()) {
            article.setComplexity(ArticleComplexity.valueOf(complexity));
        }
    }
    
    /**
     * Sorts a list of content based on the provided sorting parameters.
     *
     * @param articles  The list of content to sort
     * @param sortBy    The field to sort by (id, title, datePosted, complexity)
     * @param ascending Whether to sort in ascending order (true) or descending order (false)
     * @return A sorted list of content based on the provided parameters
     * @throws IllegalArgumentCustomException If the sortBy parameter is invalid
     */
    private List<Article> sortArticles (List<Article> articles, String sortBy, Boolean ascending)
      throws IllegalArgumentCustomException {
        if (sortBy == null || sortBy.isBlank()) {
            return articles;
        }
        boolean asc = ascending == null || ascending;
        Comparator<Article> comparator = switch (sortBy) {
            case "title" -> Comparator.comparing(Article::getTitle);
            case "datePosted" -> Comparator.comparing(Article::getDatePosted);
            case "complexity" -> Comparator.comparingInt(a -> a.getComplexity().ordinal());
            case "id" -> Comparator.comparing(Article::getId);
            default -> throw new IllegalArgumentCustomException(
              "Sorting parameter is invalid. Allowed values: id, title, datePosted, complexity.");
        };
        return articles.stream().sorted(asc ? comparator : comparator.reversed()).toList();
    }
    
    
}
