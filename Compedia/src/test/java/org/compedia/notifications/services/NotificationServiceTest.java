package org.compedia.notifications.services;

import org.compedia.CompediaApplication;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.follows.repositories.FollowRepository;
import org.compedia.notifications.entities.Notification;
import org.compedia.notifications.entities.NotificationType;
import org.compedia.notifications.repositories.NotificationRepository;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private FollowRepository followRepository;
    @Mock
    private ArticleRepository articleRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, followRepository, articleRepository);
    }

    @DisplayName("Should create one notification per follower of the author")
    @Test
    @SuppressWarnings("unchecked")
    void notifiesEveryFollower() {
        //given
        var author = new User().setId("author");
        var article = new Article().setId("aaaaaa").setAuthor(author);
        var f1 = new User().setId("f1");
        var f2 = new User().setId("f2");
        when(articleRepository.findWithAuthorAndReferencesById("aaaaaa")).thenReturn(Optional.of(article));
        when(followRepository.findAllFollowersOf("author")).thenReturn(List.of(f1, f2));

        //when
        int count = notificationService.notifyFollowersOfNewArticle("aaaaaa");

        //then
        assertEquals(2, count);
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertEquals(List.of("f1", "f2"), captor.getValue().stream().map(n -> n.getRecipient().getId()).toList());
        assertTrue(captor.getValue().stream().allMatch(n ->
            n.getType() == NotificationType.NEW_ARTICLE && !n.isRead() && n.getAuthor() == author && n.getArticle() == article));
    }

    @DisplayName("Should save nothing when the author has no followers")
    @Test
    void noFollowersNoNotifications() {
        //given
        var article = new Article().setId("aaaaaa").setAuthor(new User().setId("author"));
        when(articleRepository.findWithAuthorAndReferencesById("aaaaaa")).thenReturn(Optional.of(article));
        when(followRepository.findAllFollowersOf("author")).thenReturn(List.of());

        //when
        int count = notificationService.notifyFollowersOfNewArticle("aaaaaa");

        //then
        assertEquals(0, count);
    }

    @DisplayName("Should do nothing when the article no longer exists")
    @Test
    void missingArticleIsIgnored() {
        //given
        when(articleRepository.findWithAuthorAndReferencesById("gone00")).thenReturn(Optional.empty());

        //when / then
        assertEquals(0, notificationService.notifyFollowersOfNewArticle("gone00"));
        verifyNoInteractions(followRepository);
    }

    @DisplayName("Should delete notifications older than the given number of days")
    @Test
    void deletesOldNotifications() {
        //given
        when(notificationRepository.deleteByDateCreatedBefore(any())).thenReturn(4);

        //when
        int deleted = notificationService.deleteOlderThanDays(30);

        //then
        assertEquals(4, deleted);
        ArgumentCaptor<LocalDateTime> cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(notificationRepository).deleteByDateCreatedBefore(cutoff.capture());
        assertTrue(cutoff.getValue().isBefore(LocalDateTime.now(CompediaApplication.ZONE_ID).minusDays(29)));
        assertTrue(cutoff.getValue().isAfter(LocalDateTime.now(CompediaApplication.ZONE_ID).minusDays(31)));
    }

    @DisplayName("Should mark a notification read for its recipient")
    @Test
    void markReadByRecipient() throws Exception {
        //given
        var notification = new Notification(new User().setId("me"), new User().setId("author"), new Article(), NotificationType.NEW_ARTICLE);
        when(notificationRepository.findById(1)).thenReturn(Optional.of(notification));

        //when
        assertTrue(notificationService.markRead("me", 1));

        //then
        assertTrue(notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @DisplayName("Should forbid marking another user's notification as read")
    @Test
    void markReadByOtherUserIsForbidden() {
        //given
        var notification = new Notification(new User().setId("me"), new User().setId("author"), new Article(), NotificationType.NEW_ARTICLE);
        when(notificationRepository.findById(1)).thenReturn(Optional.of(notification));

        //when / then
        assertThrows(ForbiddenOperationException.class, () -> notificationService.markRead("intruder", 1));
        assertFalse(notification.isRead());
        verify(notificationRepository, never()).save(any());
    }
}
