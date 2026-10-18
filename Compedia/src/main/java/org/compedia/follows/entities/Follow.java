package org.compedia.follows.entities;

import org.compedia.CompediaApplication;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.compedia.users.entities.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(
    name = "follows", schema = "articles_schema",
    uniqueConstraints = @UniqueConstraint(columnNames = {"follower_id", "followee_id"})
)
@AllArgsConstructor
@NoArgsConstructor
public class Follow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "follower_id", referencedColumnName = "id", nullable = false)
    private User follower;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "followee_id", referencedColumnName = "id", nullable = false)
    private User followee;

    @Column(name = "date_created", nullable = false, updatable = false)
    private LocalDateTime dateCreated;

    public Follow(User follower, User followee) {
        this.follower = follower;
        this.followee = followee;
        this.dateCreated = LocalDateTime.now(CompediaApplication.ZONE_ID);
    }
}
