package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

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
    
    @JoinColumn(name = "article_id", referencedColumnName = "id", nullable = false)
    private String article_id;
    
}
