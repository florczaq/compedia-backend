package org.compedia.articles.services;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.comments.entities.Comment;
import org.compedia.comments.repositories.CommentRatingRepository;
import org.compedia.comments.repositories.CommentRepository;
import org.compedia.comments.services.CommentService;
import org.compedia.common.dto.RatingDTO;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.security.authentication.services.AuthenticationService;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private ArticleRatingRepository ratingRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ArticleCacheService articleCacheService;

    @Mock
    private ArticleSearchService articleSearchService;

    @Mock
    private AuthenticationService authenticationService;

    @Mock
    private ScienceArtService scienceArtService;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentRatingRepository commentRatingRepository;

    private ArticleService articleService;
    private CommentService commentService;

    @BeforeEach
    void setUp() {
        this.articleService = new ArticleService(
            articleRepository, ratingRepository, articleCacheService, articleSearchService, authenticationService, scienceArtService
        );
        this.commentService = new CommentService(
            commentRepository, commentRatingRepository, articleService, userRepository, mock(CacheManager.class)
        );
    }

    @DisplayName("Should return all content when repository provides them")
    @Test
    void getAllArticlesReturnsAllArticlesFromCache() throws IllegalArgumentCustomException {
        //given
        var testArticle1 = new Article();
        var testArticle2 = new Article();
        testArticle1.setId("test-id-1");
        testArticle2.setId("test-id-2");
        List<Article> mockArticles = List.of(testArticle1, testArticle2);
        PagedArticlesDTO mockArticlesDTO = new PagedArticlesDTO(mockArticles, 0, 10, 2, 1);
        when(articleCacheService.getAllArticles()).thenReturn(mockArticles);

        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, "id", true, null);

        //then
        assertEquals(mockArticlesDTO, result);
        verify(articleCacheService, times(1)).getAllArticles();
    }

    @DisplayName("Should return article rating when article exists")
    @Test
    void getRatingForArticleReturnsRatingForExistingArticle() {
        //given
        String articleId = "123467";
        when(ratingRepository.countByArticleIdAndPositive(articleId, true)).thenReturn(5);
        when(ratingRepository.countByArticleIdAndPositive(articleId, false)).thenReturn(2);

        //when
        RatingDTO result = articleService.getRatingForArticle(articleId);

        //then
        assertEquals(5, result.positive());
        assertEquals(2, result.negative());
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, true);
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, false);
    }

    @DisplayName("Should use Elasticsearch when search term is provided")
    @Test
    void getAllArticles_withSearchTerm_delegatesToElasticsearch() throws IllegalArgumentCustomException {
        //given
        var article = new Article();
        article.setId("es-1");
        article.setComplexity(ArticleComplexity.SIMPLE);
        when(articleSearchService.searchByText("java")).thenReturn(List.of(article));

        //when
        PagedArticlesDTO result = articleService.getAllArticles("java", 0, 10, null, null, null);

        //then
        assertEquals(1, result.totalElements());
        verify(articleSearchService).searchByText("java");
        verifyNoInteractions(articleCacheService);
    }

    @DisplayName("Should use cache when no search term is provided")
    @Test
    void getAllArticles_withoutSearchTerm_delegatesToCache() throws IllegalArgumentCustomException {
        //given
        var article = new Article();
        article.setId("cached-1");
        when(articleCacheService.getAllArticles()).thenReturn(List.of(article));

        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, null, null, null);

        //then
        assertEquals(1, result.totalElements());
        verify(articleCacheService).getAllArticles();
        verifyNoInteractions(articleSearchService);
    }

    @DisplayName("Should filter by complexity when valid filter is provided")
    @Test
    void getAllArticles_withComplexityFilter_returnsOnlyMatchingArticles() throws IllegalArgumentCustomException {
        //given
        var simple = new Article();
        simple.setId("s1");
        simple.setComplexity(ArticleComplexity.SIMPLE);
        var complex = new Article();
        complex.setId("c1");
        complex.setComplexity(ArticleComplexity.COMPLEX);
        when(articleCacheService.getAllArticles()).thenReturn(List.of(simple, complex));

        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, null, null, "SIMPLE");

        //then
        assertEquals(1, result.totalElements());
        assertEquals("s1", result.content().get(0).getId());
    }

    @DisplayName("Should return all articles when complexity filter value is invalid")
    @Test
    void getAllArticles_withInvalidComplexity_skipsFilteringAndReturnsAll() throws IllegalArgumentCustomException {
        //given
        var article1 = new Article();
        article1.setId("a1");
        var article2 = new Article();
        article2.setId("a2");
        when(articleCacheService.getAllArticles()).thenReturn(List.of(article1, article2));

        //when
        PagedArticlesDTO result = articleService.getAllArticles(null, 0, 10, null, null, "NOT_A_REAL_COMPLEXITY");

        //then
        assertEquals(2, result.totalElements());
    }

    @DisplayName("Should index article in Elasticsearch after adding")
    @Test
    void addArticle_indexesArticleInElasticsearch() {
        //given
        var user = new org.compedia.users.entities.User();
        user.setId("user1");
        var savedArticle = new Article();
        savedArticle.setId("new1");
        when(authenticationService.getUserByUuid("user1")).thenReturn(user);
        when(articleRepository.existsArticleById(any())).thenReturn(false);
        when(articleRepository.save(any())).thenReturn(savedArticle);

        //when
        articleService.addArticle("Title", "Content", "user1", "SIMPLE", List.of());

        //then
        verify(articleSearchService).index(savedArticle);
    }

    @DisplayName("Should remove article from Elasticsearch after deleting")
    @Test
    void deleteArticle_removesArticleFromElasticsearch() throws Exception {
        //given
        var user = new org.compedia.users.entities.User();
        user.setId("owner1");
        var article = new Article();
        article.setId("del1");
        article.setAuthor(user);
        when(articleRepository.findById("del1")).thenReturn(java.util.Optional.of(article));

        //when
        articleService.deleteArticle("del1", "owner1");

        //then
        verify(articleSearchService).remove("del1");
    }

    @DisplayName("Should reindex article in Elasticsearch after editing")
    @Test
    void editArticle_reindexesArticleInElasticsearch() throws Exception {
        //given
        var user = new org.compedia.users.entities.User();
        user.setId("owner1");
        var article = new Article();
        article.setId("edit1");
        article.setComplexity(ArticleComplexity.SIMPLE);
        article.setAuthor(user);
        var savedArticle = new Article();
        savedArticle.setId("edit1");
        when(articleRepository.findById("edit1")).thenReturn(java.util.Optional.of(article));
        when(articleRepository.save(any())).thenReturn(savedArticle);

        //when
        articleService.editArticle("edit1", "New Title", null, null, "owner1", List.of());

        //then
        verify(articleSearchService).index(savedArticle);
    }

    @DisplayName("Should return comments for existing article id")
    @Test
    void getCommentsForArticleReturnsCommentsForValidId() throws IllegalArgumentCustomException {
        //given
        String articleId = "ABC123";
        PagedCommentsDTO comments = new PagedCommentsDTO(List.of(new Comment(), new Comment()), 0, 2, 2, 1);
        when(commentRepository.findCommentsByArticleId(eq(articleId), any(Pageable.class)))
            .thenReturn(new PageImpl<>(comments.content()));

        //when
        PagedCommentsDTO result = commentService.getCommentsForArticle(articleId, 0, 5, "id", true);

        //then
        assertEquals(comments, result);
        verify(commentRepository, times(1)).findCommentsByArticleId(eq(articleId), any(Pageable.class));
    }

}
