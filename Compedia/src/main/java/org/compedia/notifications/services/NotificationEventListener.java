package org.compedia.notifications.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.follows.events.ArticlePublishedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {
    private final NotificationService notificationService;

    /** Runs off the publishing thread after commit; a failure here must never affect the published article. */
    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        try {
            int count = notificationService.notifyFollowersOfNewArticle(event.articleId());
            log.debug("Created {} notifications for article {}", count, event.articleId());
        } catch (Exception e) {
            log.error("Failed to notify followers of article {}", event.articleId(), e);
        }
    }
}
