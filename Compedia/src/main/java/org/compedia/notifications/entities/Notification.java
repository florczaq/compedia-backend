package org.compedia.notifications.entities;

import org.compedia.CompediaApplication;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.articles.entities.Article;
import org.compedia.users.entities.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(
    name = "notifications", schema = "articles_schema",
    indexes = @Index(name = "idx_notifications_recipient_read", columnList = "recipient_id, is_read")
)
@AllArgsConstructor
@NoArgsConstructor
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "recipient_id", referencedColumnName = "id", nullable = false)
    private User recipient;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "author_id", referencedColumnName = "id", nullable = false)
    private User author;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article article;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 50, nullable = false)
    private NotificationType type;

    @Setter
    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "date_created", nullable = false, updatable = false)
    private LocalDateTime dateCreated;

    public Notification(User recipient, User author, Article article, NotificationType type) {
        this.recipient = recipient;
        this.author = author;
        this.article = article;
        this.type = type;
        this.read = false;
        this.dateCreated = LocalDateTime.now(CompediaApplication.ZONE_ID);
    }
}
