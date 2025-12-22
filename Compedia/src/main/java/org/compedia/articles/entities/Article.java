package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.security.authentication.entities.User;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "articles", schema = "articles_schema")
@NoArgsConstructor
@AllArgsConstructor
public class Article {
    @Id
    @Column(name = "id", length = 6, nullable = false)
    @Setter
    private String id;
    
    @Column(name = "title", length = 200, nullable = false)
    private String title;
    
    @Column(name = "content", length = 10000, nullable = false)
    private String content;
    
    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", referencedColumnName = "id", nullable = false)
    private User author;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "complexity", nullable = false)
    private ArticleComplexity complexity;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", referencedColumnName = "id", nullable = false)
    private Subject subject;
    
}
