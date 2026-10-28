package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.dto.TagCountDTO;
import org.compedia.articles.services.ArticleTagService;
import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.services.ArticleService;
import org.compedia.users.entities.Role;
import org.compedia.comments.services.CommentService;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ArticleResolver {
    private final ArticleService service;
    private final ArticleTagService tagService;
    private final CommentService commentService;

    /**
     * Retrieves a paginated list of articles based on the provided search criteria, pagination, and sorting options.
     *
     * @param search     an optional search string to filter articles by title or content (defaults to an empty string, which matches all articles)
     * @param complexity an optional complexity level to filter articles (case-insensitive)
     * @param page       the page number to retrieve (0-based index)
     * @param size       the number of articles per page
     * @param sortBy     an optional field by which to sort the articles (defaults to unsorted)
     * @param ascending  an optional boolean indicating whether to sort in ascending order (defaults to true if sortBy is provided, otherwise ignored)
     * @param authorRole an optional role; only articles whose author has this role are returned
     * @return a PagedArticlesDTO containing the list of articles and pagination information
     * @throws IllegalArgumentCustomException if any of the pagination or sorting arguments are invalid
     */
    @QueryMapping
    public PagedArticlesDTO articles(
        @Argument String search, // Optional, defaults to empty string (matches all)
        @Argument String complexity, //Optional
        @Argument int page,
        @Argument int size,
        @Argument String sortBy, // Optional, defaults to unsorted
        @Argument Boolean ascending, // Optional, defaults to true if sortBy is provided, otherwise ignored
        @Argument String tag,
        @Argument Role authorRole // Optional
    ) throws IllegalArgumentCustomException {
        if (complexity != null) { // If complexity is provided, convert it to uppercase to match enum values
            complexity = complexity.toUpperCase();
        }
        return service.getAllArticles(search, page, size, sortBy, ascending, complexity, tag, authorRole);
    }

    @QueryMapping
    public List<TagCountDTO> tags(@Argument Integer limit) {
        return service.getTagCounts(limit);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public Article generateArticleTags(@Argument String articleId, Authentication authentication)
        throws EntityNotFoundException, ForbiddenOperationException, UnsuccessfulOperationException {
        return tagService.generateTags(articleId, authentication.getName());
    }

    /**
     * Retrieves an article by its ID. The result is cached to improve performance for subsequent requests with the same ID.
     *
     * @param id the ID of the article to retrieve
     * @return the Article object corresponding to the given ID
     * @throws EntityNotFoundException if no article with the given ID exists
     */
    @QueryMapping
    public Article article(@Argument String id)
        throws EntityNotFoundException {
        return service.getArticleById(id);
    }

    /**
     * Retrieves a list of all available article complexities.
     *
     * @return a list of ArticleComplexity enum values representing the different complexity levels for content
     */
    @QueryMapping
    public List<ArticleComplexity> complexities() {
        return List.of(ArticleComplexity.values());
    }

    /**
     * Retrieves the rating for a given article. This method is used as a field resolver for the "rating" field of the Article type in the GraphQL schema.
     *
     * @param article the Article object for which to retrieve the rating
     * @return a RatingDTO containing the average rating and total number of ratings for the article
     */
    @SchemaMapping(typeName = "Article", field = "rating")
    public RatingDTO getRating(Article article) {
        return service.getRatingForArticle(String.valueOf(article.getId()));
    }

    /**
     * Retrieves a paginated list of comments for a given article. This method is used as a field resolver for the "comments" field of the Article type in the GraphQL schema.
     *
     * @param article   the Article object for which to retrieve comments
     * @param page      the page number to retrieve (0-based index)
     * @param size      the number of comments per page
     * @param sortBy    the field by which to sort comments (optional, defaults to unsorted)
     * @param ascending whether to sort in ascending order (optional, defaults to true if sortBy is provided, otherwise ignored)
     * @return a PagedCommentsDTO containing the list of comments and pagination information
     * @throws IllegalArgumentCustomException if any of the pagination or sorting arguments are invalid
     */
    @SchemaMapping(typeName = "Article", field = "comments")
    public PagedCommentsDTO getComments(
        Article article, @Argument int page, @Argument int size, @Argument String sortBy,
        @Argument Boolean ascending
    )
        throws IllegalArgumentCustomException {
        return commentService.getCommentsForArticle(article.getId(), page, size, sortBy, ascending);
    }


    /**
     * Adds a new article and evicts the content cache to ensure the new article is included in future queries.
     *
     * @param title      the title of the article
     * @param content    the content of the article
     * @param complexity the complexity level of the article
     * @return the ID of the newly created article
     */
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public Article addArticle(
        @Argument String title,
        @Argument String content,
        @Argument String complexity,
        @Argument List<String> references,
        Authentication authentication
    ) throws IllegalArgumentCustomException {
        String authorId = authentication.getName();
        return service.addArticle(title, content, authorId, complexity, references);
    }

    /**
     * Deletes an article and evicts it from the cache if it is cached.
     *
     * @param articleId the ID of the article to delete
     * @return true if the article was successfully deleted, false otherwise
     */
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean deleteArticle(@Argument String articleId, Authentication authentication)
        throws EntityNotFoundException, ForbiddenOperationException {
        return service.deleteArticle(articleId, authentication.getName());
    }

    /**
     * Rates an article and updates the cache if the article is cached.
     *
     * @param articleId the ID of the article to rate
     * @param positive  true for a positive rating, false for a negative rating
     * @return a message indicating the result of the rating operation
     * @throws EntityNotFoundException if the article with the given ID does not exist
     */
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public String rateArticle(
        @Argument String articleId,
        @Argument boolean positive,
        Authentication authentication
    ) throws EntityNotFoundException {
        String userId = authentication.getName();
        return service.rateArticle(articleId, userId, positive);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public String unrateArticle(@Argument String articleId, Authentication authentication)
        throws EntityNotFoundException {
        return service.unrateArticle(articleId, authentication.getName());
    }

    @SchemaMapping(typeName = "Article", field = "myVote")
    public Boolean getMyVote(Article article, Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return null;
        return service.getMyVote(article.getId(), authentication.getName());
    }

    /**
     * Edits an article and updates the cache if the article is cached.
     *
     * @param articleId  the ID of the article to edit
     * @param title      the new title of the article
     * @param content    the new content of the article
     * @param complexity the new complexity level of the article
     * @return the updated Article object
     * @throws EntityNotFoundException if the article with the given ID does not exist
     */
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public Article editArticle(
        @Argument String articleId,
        @Argument String title,
        @Argument String content,
        @Argument String complexity,
        @Argument List<String> references,
        Authentication authentication
    ) throws EntityNotFoundException, ForbiddenOperationException, IllegalArgumentCustomException {
        return service.editArticle(articleId, title, content, complexity, authentication.getName(), references);
    }

}
