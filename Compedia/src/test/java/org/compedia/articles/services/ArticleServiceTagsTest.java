package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRatingRepository;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.security.authentication.services.AuthenticationService;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTagsTest {

    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private ArticleRatingRepository ratingRepository;
    @Mock
    private ArticleCacheService articleCacheService;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private ScienceArtService scienceArtService;

    private ArticleService articleService;

    @BeforeEach
    void setUp() {
        articleService = new ArticleService(
            articleRepository, ratingRepository, articleCacheService, authenticationService, scienceArtService);
    }

    private static Article article(String id, String... tags) {
        return new Article().setId(id).setAuthor(new User().setId("author-1")).setTags(new ArrayList<>(List.of(tags)));
    }

    @DisplayName("Should return only the articles that have the tag, ignoring case")
    @Test
    void filtersByTag() throws Exception {
        when(articleCacheService.getAllArticles()).thenReturn(List.of(
            article("aaaaaa", "Cancer", "nutrition"), article("bbbbbb", "nutrition"), article("cccccc")));

        var result = articleService.getAllArticles(null, 0, 10, null, null, null, "cancer");

        assertEquals(1, result.content().size());
        assertEquals("aaaaaa", result.content().get(0).getId());
    }

    @DisplayName("Should return nothing when no article has the tag")
    @Test
    void filtersByUnknownTag() throws Exception {
        when(articleCacheService.getAllArticles()).thenReturn(List.of(article("aaaaaa", "cancer")));

        assertEquals(0, articleService.getAllArticles(null, 0, 10, null, null, null, "history").content().size());
    }

    @DisplayName("Should not filter when the tag is empty or missing")
    @Test
    void ignoresEmptyTag() throws Exception {
        when(articleCacheService.getAllArticles()).thenReturn(List.of(article("aaaaaa", "cancer"), article("bbbbbb")));

        assertEquals(2, articleService.getAllArticles(null, 0, 10, null, null, null, " ").content().size());
        assertEquals(2, articleService.getAllArticles(null, 0, 10, null, null, null, null).content().size());
        assertEquals(2, articleService.getAllArticles(null, 0, 10, null, null, null).content().size());
    }

    @DisplayName("Should list the tags with their article counts, most used first, and use a default limit")
    @Test
    void returnsTagCounts() {
        when(articleRepository.findTagUsage(any(Pageable.class))).thenReturn(List.of(
            new Object[]{"cancer", 3L}, new Object[]{"nutrition", 1L}));

        var counts = articleService.getTagCounts(null);

        assertEquals(2, counts.size());
        assertEquals("cancer", counts.get(0).tag());
        assertEquals(3, counts.get(0).count());
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(articleRepository).findTagUsage(pageable.capture());
        assertEquals(PageRequest.of(0, 100), pageable.getValue());
    }

    @DisplayName("Should cap the number of tags that can be listed")
    @Test
    void capsTheTagLimit() {
        when(articleRepository.findTagUsage(any(Pageable.class))).thenReturn(List.of());

        articleService.getTagCounts(100000);

        verify(articleRepository).findTagUsage(PageRequest.of(0, 500));
    }

    @DisplayName("Should replace the tags of the article and evict the caches")
    @Test
    void replacesTags() throws Exception {
        Article existing = article("abc123", "old", "stale");
        when(articleRepository.findWithAuthorAndReferencesById("abc123")).thenReturn(Optional.of(existing));
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Article saved = articleService.updateTags("abc123", "author-1", List.of("cancer", "nutrition"));

        assertEquals(List.of("cancer", "nutrition"), saved.getTags());
        verify(articleCacheService).evictAllArticles();
    }

    @DisplayName("Should not let anyone but the author change the tags")
    @Test
    void rejectsOtherUsers() {
        Article existing = article("abc123", "old");
        when(articleRepository.findWithAuthorAndReferencesById("abc123")).thenReturn(Optional.of(existing));

        assertThrows(ForbiddenOperationException.class, () -> articleService.updateTags("abc123", "someone-else", List.of("x")));

        verify(articleRepository, never()).save(any(Article.class));
        assertEquals(List.of("old"), existing.getTags());
    }
}
