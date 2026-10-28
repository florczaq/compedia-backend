package org.compedia.articles.resolvers;

import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.dto.TagCountDTO;
import org.compedia.articles.services.ArticleTagService;
import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.articles.services.ArticleService;
import org.compedia.comments.services.CommentService;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Slf4j
@ExtendWith(MockitoExtension.class)
class ArticleResolverTest {

    @Mock
    private ArticleService service;

    @Mock
    private ArticleTagService tagService;

    @Mock
    private CommentService commentService;

    @InjectMocks
    private ArticleResolver resolver;

    @DisplayName("Should return all content when service provides them")
    @Test
    void articlesReturnsAllArticles() throws IllegalArgumentCustomException {
        // given
        PagedArticlesDTO mockArticlesDTO = new PagedArticlesDTO(
            List.of(new Article(), new Article()), 0, 10, 2, 1);
        when(service.getAllArticles(null, 0, 10, "id", true, null, null, null)).thenReturn(mockArticlesDTO);

        // when
        PagedArticlesDTO result = resolver.articles(null, null, 0, 10, "id", true, null, null);

        // then
        assertEquals(mockArticlesDTO, result);
        assertEquals(2, result.content().size());
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        verify(service, times(1)).getAllArticles(null, 0, 10, "id", true, null, null, null);
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should pass the tag filter to the service")
    @Test
    void articlesPassesTheTagFilter() throws IllegalArgumentCustomException {
        PagedArticlesDTO page = new PagedArticlesDTO(List.of(new Article()), 0, 10, 1, 1);
        when(service.getAllArticles(null, 0, 10, null, null, null, "cancer", null)).thenReturn(page);

        assertEquals(page, resolver.articles(null, null, 0, 10, null, null, "cancer", null));
    }

    @DisplayName("Should return the tags with their article counts")
    @Test
    void tagsReturnsCounts() {
        List<TagCountDTO> counts = List.of(new TagCountDTO("cancer", 3), new TagCountDTO("nutrition", 1));
        when(service.getTagCounts(20)).thenReturn(counts);

        assertEquals(counts, resolver.tags(20));
    }

    @DisplayName("Should generate the tags for the signed-in user")
    @Test
    void generateArticleTagsUsesTheSignedInUser() throws Exception {
        Article article = new Article().setId("abc123");
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("user-1");
        when(tagService.generateTags("abc123", "user-1")).thenReturn(article);

        assertSame(article, resolver.generateArticleTags("abc123", authentication));
    }

    @DisplayName("Should return single article by id")
    @Test
    void articleReturnsSingleArticle() throws Exception {
        // given
        Article mockArticle = new Article();
        mockArticle.setId("test-id");
        when(service.getArticleById("test-id")).thenReturn(mockArticle);

        // when
        Article result = resolver.article("test-id");

        // then
        assertEquals(mockArticle, result);
        assertEquals("test-id", result.getId());
        verify(service, times(1)).getArticleById("test-id");
    }

    @DisplayName("Should return all complexity values")
    @Test
    void complexitiesReturnsAllValues() {
        //given

        //when
        List<ArticleComplexity> result = resolver.complexities();

        //then
        assertNotNull(result);
        assertEquals(ArticleComplexity.values().length, result.size());
        assertTrue(result.contains(ArticleComplexity.SIMPLE));
        assertTrue(result.contains(ArticleComplexity.INTERMEDIATE));
        assertTrue(result.contains(ArticleComplexity.COMPLEX));
        verifyNoInteractions(service, commentService);
    }

    @DisplayName("Should return rating for article via resolver")
    @Test
    void getRatingReturnsRatingDTO() {
        // given
        Article article = new Article();
        article.setId("ABC123");
        RatingDTO mockRating = new RatingDTO(3, 1);
        when(service.getRatingForArticle(article.getId())).thenReturn(mockRating);

        // when
        RatingDTO result = resolver.getRating(article);

        // then
        assertNotNull(result);
        assertEquals(3, result.positive());
        assertEquals(1, result.negative());
        verify(service, times(1)).getRatingForArticle(article.getId());
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should return comments for article")
    @Test
    void getCommentsReturnsPagedComments() throws Exception {
        // given
        Article article = new Article();
        article.setId("test-id");
        PagedCommentsDTO mockComments = new PagedCommentsDTO(List.of(), 0, 10, 0, 0);
        when(commentService.getCommentsForArticle("test-id", 0, 10, "id", true))
            .thenReturn(mockComments);

        // when
        PagedCommentsDTO result = resolver.getComments(article, 0, 10, "id", true);

        // then
        assertEquals(mockComments, result);
        verify(commentService, times(1)).getCommentsForArticle("test-id", 0, 10, "id", true);
        verifyNoMoreInteractions(commentService);
    }

    @DisplayName("addArticle mutation should delegate to service")
    @Test
    void addArticleDelegatesToArticleService() throws Exception {
        // given
        String title = "Test Title";
        String content = "Test Content";
        String authorId = "user1";

        ArticleComplexity complexity = ArticleComplexity.SIMPLE;
        String expectedId = "NEW-ARTICLE-ID";

        when(service.addArticle(title, content, authorId, "SIMPLE", List.of()))
            .thenReturn(
                new Article(expectedId, title, content, LocalDateTime.now(), new User(), complexity, null, null, null, null, null));

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(authorId);

        // when
        String result = resolver.addArticle(title, content, "SIMPLE", List.of(), authentication).getId();

        // then
        assertEquals(expectedId, result);
        verify(service, times(1)).addArticle(title, content, authorId, "SIMPLE", List.of());
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should delete article and delegate to service")
    @Test
    void deleteArticleDelegatesToService() throws Exception {
        // given
        String articleId = "test-id";
        String requesterId = "user1";
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(requesterId);
        when(service.deleteArticle(articleId, requesterId)).thenReturn(true);

        // when
        boolean result = resolver.deleteArticle(articleId, authentication);

        // then
        assertTrue(result);
        verify(service, times(1)).deleteArticle(articleId, requesterId);
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should rate article")
    @Test
    void rateArticleCallsService() throws Exception {
        // given
        String articleId = "test-id";
        String userId = "user1";
        boolean positive = true;
        String expectedResponse = "Rating added";

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(userId);

        when(service.rateArticle(articleId, userId, positive)).thenReturn(expectedResponse);

        // when
        String result = resolver.rateArticle(articleId, positive, authentication);

        // then
        assertEquals(expectedResponse, result);
        verify(service, times(1)).rateArticle(articleId, userId, positive);
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should edit article and delegate to service")
    @Test
    void editArticleDelegatesToService() throws Exception {
        // given
        String articleId = "test-id";
        String title = "Updated Title";
        String content = "Updated Content";
        String complexity = "MEDIUM";

        String requesterId = "user1";
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(requesterId);

        Article updatedArticle = new Article();
        updatedArticle.setId(articleId);
        when(service.editArticle(articleId, title, content, complexity, requesterId, List.of())).thenReturn(updatedArticle);

        // when
        Article result = resolver.editArticle(articleId, title, content, complexity, List.of(), authentication);

        // then
        assertEquals(updatedArticle, result);
        verify(service, times(1)).editArticle(articleId, title, content, complexity, requesterId, List.of());
        verifyNoMoreInteractions(service);
    }

    @DisplayName("Should handle exceptions when service throws them")
    @Test
    void handlesServiceExceptions() throws IllegalArgumentCustomException {
        //given
        when(service.getAllArticles(null, 0, 10, "id", true, null, null, null))
            .thenThrow(new IllegalArgumentCustomException("Invalid arguments"));

        //when
        assertThrows(
            IllegalArgumentCustomException.class,
            () -> resolver.articles(null, null, 0, 10, "id", true, null, null)
        );

        //then
        verify(service, times(1)).getAllArticles(null, 0, 10, "id", true, null, null, null);
    }
}
