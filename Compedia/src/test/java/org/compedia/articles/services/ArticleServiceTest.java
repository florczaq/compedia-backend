package org.compedia.articles.services;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.comments.entities.Comment;
import org.compedia.articles.repositories.*;
import org.compedia.comments.repositories.CommentRatingRepository;
import org.compedia.comments.repositories.CommentRepository;
import org.compedia.comments.services.CommentService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.security.authentication.repositories.UserRepository;
import org.compedia.security.authentication.services.AuthenticationService;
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
            articleRepository, ratingRepository, articleCacheService, authenticationService, scienceArtService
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
