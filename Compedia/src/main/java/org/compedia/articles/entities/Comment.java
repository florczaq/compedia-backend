package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.security.authentication.entities.User;

import java.time.LocalDateTime;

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
    
    @Column(name = "content", length = 5000, nullable = false)
    private String content;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private User user;
    
    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article article;
    
    @Column(name = "edited_at")
    private LocalDateTime editedAt;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id", referencedColumnName = "id")
    private Comment parentComment;
    
    public Comment (String content, User user, Article article) {
        this.content = content;
        this.user = user;
        this.article = article;
        this.datePosted = LocalDateTime.now();
    }
    
    public Comment (String content, User user, Article article, Comment parentComment) {
        this.content = content;
        this.user = user;
        this.article = article;
        this.parentComment = parentComment;
        this.datePosted = LocalDateTime.now();
    }
}
