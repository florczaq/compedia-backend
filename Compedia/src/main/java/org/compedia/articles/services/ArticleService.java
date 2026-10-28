package org.compedia.articles.services;

import org.compedia.CompediaApplication;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotBlank;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.dto.TagCountDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.common.annotations.ValidArticle;
import org.compedia.common.annotations.ValidArticleIdFormat;
import org.compedia.common.annotations.ValidComplexity;
import org.compedia.articles.entities.Article;
import org.compedia.users.entities.Role;
import org.compedia.articles.entities.ArticleRating;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.common.generator.IdGenerator;
import org.compedia.common.generator.enums.CHARACTERS;
import org.compedia.articles.mappers.ArticlesMapper;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.users.entities.User;
import org.compedia.security.authentication.services.AuthenticationService;
import org.compedia.follows.events.ArticlePublishedEvent;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class ArticleService {
    private static final int DEFAULT_TAG_LIMIT = 100;
    private static final int MAX_TAG_LIMIT = 500;

    private final ArticleRepository articleRepository;
    private final ArticleRatingRepository ratingRepository;
    private final ArticleCacheService articleCacheService;
    private final AuthenticationService authenticationService;
    private final ScienceArtService scienceArtService;
    private final ApplicationEventPublisher eventPublisher;

    public PagedArticlesDTO getAllArticles(
        String search,
        int page,
        int size,
        String sortBy,
        Boolean ascending,
        @ValidComplexity(allowNull = true, allowBlank = true)
        String complexityFilter
    ) throws IllegalArgumentCustomException {
        return getAllArticles(search, page, size, sortBy, ascending, complexityFilter, null);
    }

    public PagedArticlesDTO getAllArticles(
        String search,
        int page,
        int size,
        String sortBy,
        Boolean ascending,
        @ValidComplexity(allowNull = true, allowBlank = true)
        String complexityFilter,
        String tag
    ) throws IllegalArgumentCustomException {
        return getAllArticles(search, page, size, sortBy, ascending, complexityFilter, tag, null);
    }

    public PagedArticlesDTO getAllArticles(
        String search,
        int page,
        int size,
        String sortBy,
        Boolean ascending,
        @ValidComplexity(allowNull = true, allowBlank = true)
        String complexityFilter,
        String tag,
        Role authorRole
    ) throws IllegalArgumentCustomException {
        List<Article> articles = (search != null && !search.isBlank())
            ? searchArticles(search)
            : articleCacheService.getAllArticles();

        articles = filterByComplexity(articles, complexityFilter);
        articles = filterByTag(articles, tag);
        articles = filterByAuthorRole(articles, authorRole);
        articles = sortArticles(articles, sortBy, ascending);

        return ArticlesMapper.toPagedArticlesDTO(ArticlesMapper.toPage(articles, page, size));
    }

    public List<TagCountDTO> getTagCounts(Integer limit) {
        int size = limit == null || limit <= 0 ? DEFAULT_TAG_LIMIT : Math.min(limit, MAX_TAG_LIMIT);
        return articleRepository.findTagUsage(PageRequest.of(0, size)).stream()
            .map(row -> new TagCountDTO((String) row[0], ((Number) row[1]).intValue()))
            .toList();
    }

    private List<Article> filterByAuthorRole(List<Article> articles, Role authorRole) {
        if (authorRole == null) return articles;
        return articles.stream()
            .filter(article -> article.getAuthor() != null && article.getAuthor().getRole() == authorRole)
            .toList();
    }

    private List<Article> filterByTag(List<Article> articles, String tag) {
        if (tag == null || tag.isBlank()) return articles;
        String wanted = tag.strip();
        return articles.stream()
            .filter(article -> article.getTags() != null
                               && article.getTags().stream().anyMatch(existing -> existing.equalsIgnoreCase(wanted)))
            .toList();
    }

    private List<Article> searchArticles(String search) {
        String escaped = search.trim().toLowerCase()
            .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        List<Article> found = articleRepository.searchByText("%" + escaped + "%");

        Set<String> similarTags = TagSearchMatcher.matchingTags(search, articleRepository.findDistinctTags());
        if (similarTags.isEmpty()) return found;

        Map<String, Article> merged = new LinkedHashMap<>();
        found.forEach(article -> merged.put(article.getId(), article));
        articleRepository.findByAnyTag(similarTags).forEach(article -> merged.putIfAbsent(article.getId(), article));
        if (merged.size() == found.size()) return found;
        return merged.values().stream()
            .sorted(Comparator.comparing(Article::getDatePosted, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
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

    public Article addArticle(
        @NotBlank String title,
        @NotBlank String content,
        @NotBlank String authorId,
        @ValidComplexity String complexity,
        List<String> references
    ) throws IllegalArgumentCustomException {
        User user = authenticationService.getUserByUuid(authorId);
        String generatedId = generateUniqueArticleId();
        ArticleComplexity complexityValue = ArticleComplexity.valueOf(complexity.toUpperCase());

        List<ScientificArticle> scientificArticlesReferences = resolveReferences(references);

        Article newArticle = new Article()
            .setId(generatedId)
            .setTitle(title)
            .setContent(content)
            .setDatePosted(LocalDateTime.now(CompediaApplication.ZONE_ID))
            .setAuthor(user)
            .setComplexity(complexityValue)
            .setReferences(scientificArticlesReferences);

        var savedArticle = articleRepository.save(newArticle);

        articleCacheService.evictAllArticles();
        eventPublisher.publishEvent(new ArticlePublishedEvent(savedArticle.getId(), authorId));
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
    ) throws EntityNotFoundException, ForbiddenOperationException, IllegalArgumentCustomException {
        var article = findArticleById(articleId);
        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can edit this article");
        }

        updateArticleFields(article, title, content, complexity, references);

        var savedArticle = articleRepository.save(article);
        articleCacheService.evictAllArticles();
        return savedArticle;
    }

    @Transactional
    @CacheEvict(value = "article", key = "#articleId")
    public Article updateTags(
        @NonNull @ValidArticleIdFormat String articleId,
        @NonNull String requesterUserId,
        @NonNull List<String> tags
    ) throws EntityNotFoundException, ForbiddenOperationException {
        var article = findArticleById(articleId);
        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can change the tags of this article");
        }

        article.setTags(new ArrayList<>(tags));

        var savedArticle = articleRepository.save(article);
        articleCacheService.evictAllArticles();
        return savedArticle;
    }


    public String rateArticle(@NonNull @ValidArticle String articleId,
                              @NonNull String userId,
                              boolean positive
    ) throws EntityNotFoundException {

        var article = findArticleById(articleId);
        var user = authenticationService.getUserByUuid(userId);

        ratingRepository.findByUserIdAndArticleId(userId, articleId).ifPresentOrElse(
            existing -> updateRating(existing, positive),
            () -> {
                try {
                    ratingRepository.save(new ArticleRating(user, positive, article));
                } catch (DataIntegrityViolationException e) {
                    ratingRepository.findByUserIdAndArticleId(userId, articleId)
                        .ifPresentOrElse(existing -> updateRating(existing, positive), () -> { throw e; });
                }
            }
        );

        return article.getId();
    }

    private void updateRating(ArticleRating existing, boolean positive) {
        existing.setPositive(positive);
        ratingRepository.save(existing);
    }

    @Transactional
    public String unrateArticle(@NonNull @ValidArticle String articleId, @NonNull String userId)
        throws EntityNotFoundException {
        var article = findArticleById(articleId);
        ratingRepository.deleteByUserIdAndArticleId(userId, articleId);
        return article.getId();
    }

    /** The user's vote on an article: true = up, false = down, null = no vote. */
    public Boolean getMyVote(String articleId, String userId) {
        return ratingRepository.findByUserIdAndArticleId(userId, articleId)
            .map(ArticleRating::isPositive)
            .orElse(null);
    }

    private Article findArticleById(String articleId) throws EntityNotFoundException {
        return articleRepository
            .findWithAuthorAndReferencesById(articleId)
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
    ) throws IllegalArgumentCustomException {
        if (title != null) {
            if (title.isBlank()) throw new IllegalArgumentCustomException("Title cannot be blank.");
            article.setTitle(title);
        }

        if (content != null) {
            if (content.isBlank()) throw new IllegalArgumentCustomException("Content cannot be blank.");
            article.setContent(content);
            if (article.getAssets() != null) {
                article.getAssets().removeIf(asset -> !content.contains(asset.getId()));
            }
        }

        if (complexity != null && !complexity.isBlank()) {
            article.setComplexity(ArticleComplexity.valueOf(complexity.toUpperCase()));
        }

        // null = unchanged, empty list = clear all references
        if (references != null) {
            article.setReferences(resolveReferences(references));
        }
    }

    /**
     * Resolves DOIs to scientific articles. A DOI that can't be resolved fails the whole call,
     * so a reference is never dropped silently.
     */
    private List<ScientificArticle> resolveReferences(List<String> references)
        throws IllegalArgumentCustomException {
        if (references == null) return new ArrayList<>();
        List<ScientificArticle> resolved = new ArrayList<>();
        for (String doi : references) {
            resolved.add(scienceArtService.getDOIMetadata(doi));
        }
        return resolved;
    }

    /** Positive and negative vote counts per article id, from one aggregate query. */
    private Map<String, int[]> loadRatings() {
        Map<String, int[]> ratings = new HashMap<>();
        for (Object[] row : ratingRepository.countRatingsPerArticle()) {
            ratings.put((String) row[0], new int[]{((Number) row[1]).intValue(), ((Number) row[2]).intValue()});
        }
        return ratings;
    }

    private List<Article> sortArticles(List<Article> articles, String sortBy, Boolean ascending)
        throws IllegalArgumentCustomException {
        if (sortBy == null || sortBy.isBlank()) {
            return articles;
        }
        boolean asc = ascending == null || ascending;
        Map<String, int[]> ratings = (sortBy.equals("rating") || sortBy.equals("ratingCount"))
            ? loadRatings() : Map.of();
        Comparator<Article> comparator = switch (sortBy) {
            case "rating" -> Comparator.comparingInt(a -> {
                int[] r = ratings.get(a.getId());
                return r == null ? 0 : r[0] - r[1];
            });
            case "ratingCount" -> Comparator.comparingInt(a -> {
                int[] r = ratings.get(a.getId());
                return r == null ? 0 : r[0] + r[1];
            });
            case "title" -> Comparator.comparing(Article::getTitle);
            case "datePosted" -> Comparator.comparing(Article::getDatePosted);
            case "complexity" -> Comparator.comparingInt(a -> a.getComplexity().ordinal());
            case "id" -> Comparator.comparing(Article::getId);
            default -> throw new IllegalArgumentCustomException(
                "Sorting parameter is invalid. Allowed values: id, title, datePosted, complexity, rating, ratingCount.");
        };
        return articles.stream().sorted(asc ? comparator : comparator.reversed()).toList();
    }


}
