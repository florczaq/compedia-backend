package org.compedia.notifications.cron;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.notifications.services.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredNotificationDeletion {
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 3 * * ?")
    public void clearOldNotifications() {
        log.info("Deleted {} notifications", notificationService.deleteOlderThanDays(30));
    }
}
