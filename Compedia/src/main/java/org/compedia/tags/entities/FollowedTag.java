package org.compedia.tags.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.compedia.CompediaApplication;
import org.compedia.users.entities.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(
    name = "followed_tags", schema = "articles_schema",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "tag"})
)
@AllArgsConstructor
@NoArgsConstructor
public class FollowedTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;

    @Column(name = "tag", length = 30, nullable = false)
    private String tag;

    @Column(name = "date_created", nullable = false, updatable = false)
    private LocalDateTime dateCreated;

    public FollowedTag(User user, String tag) {
        this.user = user;
        this.tag = tag;
        this.dateCreated = LocalDateTime.now(CompediaApplication.ZONE_ID);
    }
}
