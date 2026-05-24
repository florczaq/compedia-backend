package org.compedia.assets.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.compedia.articles.entities.Article;

@Getter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "articles_assets", schema = "articles_schema")
public class AssetMetadata {
    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;
    
    @Column(name = "name", nullable = false)
    private String name;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private Article article;
}


