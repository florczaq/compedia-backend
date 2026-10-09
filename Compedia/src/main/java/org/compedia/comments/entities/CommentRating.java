package org.compedia.comments.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.users.entities.User;

@Entity
@Table(
    name = "comments_ratings", schema = "articles_schema",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "comment_id"})
)
@Getter
@NoArgsConstructor
public class CommentRating {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;
    
    @Setter
    @Column(name = "positive", nullable = false)
    private boolean positive;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", referencedColumnName = "id", nullable = false)
    private Comment comment;

    public CommentRating (User user, boolean positive, Comment comment) {
        this.user = user;
        this.positive = positive;
        this.comment = comment;
    }
}
