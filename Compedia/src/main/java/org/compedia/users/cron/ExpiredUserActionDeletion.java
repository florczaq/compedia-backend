package org.compedia.users.cron;

import org.compedia.CompediaApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@RequiredArgsConstructor
@Component
public class ExpiredUserActionDeletion {

    private final UserActionRequestRepository userActionRequestRepository;

    @Scheduled(cron = "0 0 0 1 * ?")
    public void clearExpiredUserActions() {
        log.info("Scheduler started: clearExpiredUserActions");
        int beforeDeletionCount = userActionRequestRepository.findAll().size();
        userActionRequestRepository.deleteByExpirationDateBefore(LocalDateTime.now(CompediaApplication.ZONE_ID));
        int afterDeletionCount = userActionRequestRepository.findAll().size();
        log.info("Deleted: {}", (beforeDeletionCount - afterDeletionCount));
    }
}
