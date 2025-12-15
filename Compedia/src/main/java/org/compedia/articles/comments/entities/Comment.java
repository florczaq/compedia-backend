package org.compedia.articles.comments.entities;

import jakarta.persistence.*;
import lombok.Getter;
import org.compedia.articles.entities.Article;
import org.compedia.security.authentication.entities.User;

import java.time.LocalDateTime;

@Entity
@Table(name = "articles_comments")
@Getter
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;
    
    @Column(name = "content", length = 5000, nullable = false)
    private String content;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;
    
    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article articleId;
    
    @Column(name = "edited_at")
    private LocalDateTime edited_at;
}
