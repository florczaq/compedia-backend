package org.compedia.notifications.services;

import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.CompediaApplication;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.follows.repositories.FollowRepository;
import org.compedia.notifications.dto.PagedNotificationsDTO;
import org.compedia.notifications.entities.Notification;
import org.compedia.notifications.entities.NotificationType;
import org.compedia.notifications.repositories.NotificationRepository;
import org.compedia.users.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationRepository notificationRepository;
    private final FollowRepository followRepository;
    private final ArticleRepository articleRepository;

    @Transactional
    public int notifyFollowersOfNewArticle(@NonNull String articleId) {
        Article article = articleRepository.findWithAuthorAndReferencesById(articleId).orElse(null);
        if (article == null || article.getAuthor() == null) return 0;

        User author = article.getAuthor();
        List<Notification> notifications = followRepository.findAllFollowersOf(author.getId()).stream()
            .map(follower -> new Notification(follower, author, article, NotificationType.NEW_ARTICLE))
            .toList();
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    public PagedNotificationsDTO list(@NonNull String userId, int page, int size) {
        Page<Notification> result = notificationRepository.findByRecipientIdOrderByDateCreatedDescIdDesc(
            userId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
        return new PagedNotificationsDTO(
            result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    public long unreadCount(@NonNull String userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public boolean markRead(@NonNull String userId, int notificationId)
        throws EntityNotFoundException, ForbiddenOperationException {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new EntityNotFoundException("Notification with id: [" + notificationId + "] does not exist."));
        if (!notification.getRecipient().getId().equals(userId)) {
            throw new ForbiddenOperationException("This notification belongs to another user");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
        return true;
    }

    @Transactional
    public int markAllRead(@NonNull String userId) {
        return notificationRepository.markAllRead(userId);
    }

    @Transactional
    public int deleteOlderThanDays(int days) {
        return notificationRepository.deleteByDateCreatedBefore(LocalDateTime.now(CompediaApplication.ZONE_ID).minusDays(days));
    }
}
