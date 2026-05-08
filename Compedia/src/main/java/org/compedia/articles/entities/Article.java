package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.security.authentication.entities.User;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "articles", schema = "articles_schema")
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("JpaDataSourceORMInspection")
public class Article {
    @Id
    @Column(name = "id", length = 6, nullable = false)
    @Setter
    private String id;
    
    @Column(name = "title", length = 200, nullable = false)
    private String title;
    
    @Lob
    @Column(name = "content", nullable = false)
    private String content;
    
    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", referencedColumnName = "id")
    private User author;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "complexity", nullable = false, length = 100)
    private ArticleComplexity complexity;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", referencedColumnName = "id")
    private Subject subject;
    
    // Relationships: cascade deletions
    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Comment> comments;

    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<AssetMetadata> assets;

    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ArticleRating> ratings;
}


