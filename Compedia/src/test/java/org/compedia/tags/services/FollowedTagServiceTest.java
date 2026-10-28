package org.compedia.tags.services;

import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.tags.entities.FollowedTag;
import org.compedia.tags.repositories.FollowedTagRepository;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowedTagServiceTest {
    @Mock
    private FollowedTagRepository followedTagRepository;
    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private UserRepository userRepository;

    private FollowedTagService followedTagService;

    @BeforeEach
    void setUp() {
        followedTagService = new FollowedTagService(followedTagRepository, articleRepository, userRepository);
    }

    private void userExists() {
        when(userRepository.findFirstById("u1")).thenReturn(Optional.of(new User().setId("u1")));
    }

    @DisplayName("Should store the tag stripped and lowercase")
    @Test
    void followNormalizesTag() throws Exception {
        //given
        userExists();
        when(followedTagRepository.existsByUserIdAndTag("u1", "nutrition")).thenReturn(false);

        //when
        assertTrue(followedTagService.followTag("u1", "  Nutrition "));

        //then
        ArgumentCaptor<FollowedTag> captor = ArgumentCaptor.forClass(FollowedTag.class);
        verify(followedTagRepository).save(captor.capture());
        assertEquals("nutrition", captor.getValue().getTag());
    }

    @DisplayName("Should reject blank and too long tags")
    @Test
    void followRejectsInvalidTag() {
        //when / then
        var blank = assertThrows(IllegalArgumentCustomException.class, () -> followedTagService.followTag("u1", "   "));
        assertEquals("INVALID_TAG", blank.getErrorCode());
        assertThrows(IllegalArgumentCustomException.class, () -> followedTagService.followTag("u1", "a".repeat(31)));
        verify(followedTagRepository, never()).save(any());
    }

    @DisplayName("Should not save again when the tag is already followed")
    @Test
    void followIsIdempotent() throws Exception {
        //given
        userExists();
        when(followedTagRepository.existsByUserIdAndTag("u1", "cancer")).thenReturn(true);

        //when
        assertTrue(followedTagService.followTag("u1", "Cancer"));

        //then
        verify(followedTagRepository, never()).save(any());
    }

    @DisplayName("Should swallow a unique-constraint race when the tag was followed concurrently")
    @Test
    void followSurvivesConcurrentInsert() throws Exception {
        //given
        userExists();
        when(followedTagRepository.existsByUserIdAndTag("u1", "cancer")).thenReturn(false, true);
        when(followedTagRepository.save(any(FollowedTag.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        //when / then
        assertTrue(followedTagService.followTag("u1", "cancer"));
    }

    @DisplayName("Should delete the normalized tag on unfollow")
    @Test
    void unfollowDeletes() throws Exception {
        //when
        assertTrue(followedTagService.unfollowTag("u1", " Cancer"));

        //then
        verify(followedTagRepository).deleteByUserIdAndTag("u1", "cancer");
    }

    @DisplayName("Should return an empty page without querying articles when no tags are followed")
    @Test
    void feedIsEmptyWithoutFollowedTags() {
        //given
        when(followedTagRepository.findTagsByUserId("u1")).thenReturn(List.of());

        //when
        PagedArticlesDTO result = followedTagService.getFeed("u1", 0, 20);

        //then
        assertTrue(result.content().isEmpty());
        assertEquals(0, result.totalElements());
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("Should query articles by followed tags with clamped paging")
    @Test
    void feedQueriesArticlesByFollowedTags() {
        //given
        var article = new Article().setId("aaaaaa");
        when(followedTagRepository.findTagsByUserId("u1")).thenReturn(List.of("cancer", "nutrition"));
        when(articleRepository.findByAnyTagIgnoreCase(any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(article), PageRequest.of(0, 100), 1));

        //when
        PagedArticlesDTO result = followedTagService.getFeed("u1", -3, 500);

        //then
        assertEquals(List.of(article), result.content());
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(articleRepository).findByAnyTagIgnoreCase(eq(List.of("cancer", "nutrition")), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(100, pageable.getValue().getPageSize());
    }
}
