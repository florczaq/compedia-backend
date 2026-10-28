package org.compedia.comments.entities;

import org.compedia.CompediaApplication;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.articles.entities.Article;
import org.compedia.users.entities.User;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "articles_comments", schema = "articles_schema")
@Getter
@Setter
@NoArgsConstructor
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;
    
    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;
    
    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article article;
    
    @Column(name = "edited_at")
    private LocalDateTime editedAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id", referencedColumnName = "id")
    private Comment parentComment;
    
    // Relationships
    @OneToMany(mappedBy = "parentComment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Comment> replies;

    @OneToMany(mappedBy = "comment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CommentRating> ratings;

    public Comment (String content, User user, Article article) {
        this.content = content;
        this.user = user;
        this.article = article;
        this.datePosted = LocalDateTime.now(CompediaApplication.ZONE_ID);
    }
    
    public Comment (String content, User user, Article article, Comment parentComment) {
        this.content = content;
        this.user = user;
        this.article = article;
        this.parentComment = parentComment;
        this.datePosted = LocalDateTime.now(CompediaApplication.ZONE_ID);
    }
}
