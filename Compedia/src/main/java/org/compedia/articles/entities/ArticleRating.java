package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.Getter;
import org.compedia.security.authentication.entities.User;

@Getter
@Entity
@Table(name = "articles_ratings", schema = "articles_schema")
public class ArticleRating {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;
    
    @Column(name = "positive", nullable = false)
    private boolean positive;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article article;
}
