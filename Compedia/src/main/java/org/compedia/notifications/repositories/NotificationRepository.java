package org.compedia.notifications.repositories;

import org.compedia.notifications.entities.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    @EntityGraph(attributePaths = {"article", "article.author", "author"})
    Page<Notification> findByRecipientIdOrderByDateCreatedDescIdDesc(String recipientId, Pageable pageable);

    long countByRecipientIdAndReadFalse(String recipientId);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.id = :recipientId and n.read = false")
    int markAllRead(String recipientId);

    @Modifying
    @Query("delete from Notification n where n.dateCreated < :cutoff")
    int deleteByDateCreatedBefore(LocalDateTime cutoff);
}
