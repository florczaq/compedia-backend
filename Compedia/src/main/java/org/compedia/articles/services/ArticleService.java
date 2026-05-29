package org.compedia.articles.services;

import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.common.annotations.ValidArticle;
import org.compedia.common.annotations.ValidArticleIdFormat;
import org.compedia.common.annotations.ValidComplexity;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.ArticleRating;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.common.generator.IdGenerator;
import org.compedia.common.generator.enums.CHARACTERS;
import org.compedia.articles.mappers.ArticlesMapper;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.users.entities.User;
import org.compedia.security.authentication.services.AuthenticationService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final ArticleRatingRepository ratingRepository;
    private final ArticleCacheService articleCacheService;
    private final ArticleSearchService articleSearchService;
    private final AuthenticationService authenticationService;
    private final ScienceArtService scienceArtService;

    public PagedArticlesDTO getAllArticles(
        String search,
        int page,
        int size,
        String sortBy,
        Boolean ascending,
        @ValidComplexity(allowNull = true, allowBlank = true)
        String complexityFilter
    ) throws IllegalArgumentCustomException {
        List<Article> articles = (search != null && !search.isBlank())
            ? articleSearchService.searchByText(search)
            : articleCacheService.getAllArticles();

        articles = filterByComplexity(articles, complexityFilter);
        articles = sortArticles(articles, sortBy, ascending);

        return ArticlesMapper.toPagedArticlesDTO(ArticlesMapper.toPage(articles, page, size));
    }

    private List<Article> filterByComplexity(List<Article> articles, String complexityFilter) {
        if (complexityFilter == null || complexityFilter.isBlank()) return articles;
        try {
            ArticleComplexity complexity = ArticleComplexity.valueOf(complexityFilter);
            return articles.stream()
                .filter(article -> article.getComplexity() == complexity)
                .toList();
        } catch (IllegalArgumentException e) {
            return articles;
        }
    }

    @Cacheable(value = "article", key = "#articleId")
    public Article getArticleById(@NonNull @ValidArticle String articleId)
        throws EntityNotFoundException {
        return findArticleById(articleId);
    }


    public RatingDTO getRatingForArticle(@NonNull @ValidArticle String articleId) {
        int positive = ratingRepository.countByArticleIdAndPositive(articleId, true);
        int negative = ratingRepository.countByArticleIdAndPositive(articleId, false);
        return new RatingDTO(positive, negative);
    }

    @CachePut(value = "article", key = "#result.id")
    public Article addArticle(
        @NotBlank String title,
        @NotBlank String content,
        @NotBlank String authorId,
        @ValidComplexity String complexity,
        List<String> tags,
        List<String> references
    ) {
        User user = authenticationService.getUserByUuid(authorId);
        String generatedId = generateUniqueArticleId();
        ArticleComplexity complexityValue = ArticleComplexity.valueOf(complexity.toUpperCase());

        List<ScientificArticle> scientificArticlesReferences = references.stream().map(
            doi -> {
                try {
                    return scienceArtService.getDOIMetadata(doi);
                } catch (IllegalArgumentCustomException e) {
                    log.warn("Reference with DOI {} not found for article {}, skipping this reference.", doi, generatedId);
                    return null;
                }
            }).filter(Objects::nonNull).toList();

        Article newArticle = new Article()
            .setId(generatedId)
            .setTitle(title)
            .setContent(content)
            .setDatePosted(LocalDateTime.now())
            .setAuthor(user)
            .setComplexity(complexityValue)
            .setTags(tags)
            .setReferences(scientificArticlesReferences);

        var savedArticle = articleRepository.save(newArticle);

        articleSearchService.index(savedArticle);
        articleCacheService.evictAllArticles();
        return savedArticle;
    }

    @Transactional
    @CacheEvict(value = "article", key = "#articleId")
    public boolean deleteArticle(@NonNull @ValidArticle String articleId, @NonNull String requesterUserId)
        throws EntityNotFoundException, ForbiddenOperationException {
        var article = findArticleById(articleId);
        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can delete this article");
        }
        try {
            articleRepository.deleteById(articleId);
            articleSearchService.remove(articleId);
            articleCacheService.evictAllArticles();
            return true;
        } catch (InvalidDataAccessApiUsageException e) {
            log.error("Failed to delete article with id {} due to invalid data access usage.", articleId, e);
            return false;
        }
    }


    @Transactional
    @CacheEvict(value = "article", key = "#articleId")
    public Article editArticle(
        @NonNull @ValidArticleIdFormat String articleId,
        String title,
        String content,
        @ValidComplexity(allowNull = true) String complexity,
        @NonNull String requesterUserId,
        List<String> references
    ) throws EntityNotFoundException, ForbiddenOperationException {
        var article = findArticleById(articleId);
        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can edit this article");
        }

        updateArticleFields(article, title, content, complexity, references);

        var savedArticle = articleRepository.save(article);
        articleSearchService.index(savedArticle);
        articleCacheService.evictAllArticles();
        return savedArticle;
    }


    public String rateArticle(@NonNull @ValidArticle String articleId,
                              @NonNull String userId,
                              boolean positive
    ) throws EntityNotFoundException {

        var article = findArticleById(articleId);
        var user = authenticationService.getUserByUuid(userId);

        ratingRepository.save(new ArticleRating(user, positive, article));

        return article.getId();
    }

    private Article findArticleById(String articleId) throws EntityNotFoundException {
        return articleRepository
            .findById(articleId)
            .orElseThrow(() -> new EntityNotFoundException(
                "[findArticleId] Article with id: [" + articleId + "] does not exist."));
    }

    private String generateUniqueArticleId() {
        String generatedId;
        do {
            generatedId = IdGenerator.generateId(6, CHARACTERS.ALL);
        } while (articleRepository.existsArticleById(generatedId));
        return generatedId;
    }

    private void updateArticleFields(
        Article article,
        String title,
        String content,
        @ValidComplexity String complexity,
        List<String> references
    ) {
        if (title != null && !title.isBlank()) {
            article.setTitle(title);
        }

        if (content != null && !content.isBlank()) {
            article.setContent(content);
        }
        if (complexity != null && !complexity.isBlank()) {
            article.setComplexity(ArticleComplexity.valueOf(complexity.toUpperCase()));
        }

        if (references != null && !references.isEmpty()) {
            article.setReferences(references.stream().map(
                doi -> {
                    try {
                        return scienceArtService.getDOIMetadata(doi);
                    } catch (IllegalArgumentCustomException skip) {
                        return null;
                    }
                }).filter(Objects::nonNull).toList());
        }

    }

    private List<Article> sortArticles(List<Article> articles, String sortBy, Boolean ascending)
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
