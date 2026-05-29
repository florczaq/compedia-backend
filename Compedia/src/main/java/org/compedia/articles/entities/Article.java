package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.compedia.articles.enums.ArticleComplexity;
import org.compedia.assets.entities.AssetMetadata;
import org.compedia.comments.entities.Comment;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.users.entities.User;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "articles", schema = "articles_schema")
@Document(indexName = "articles")
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class Article {
    @Id
    @Column(name = "id", length = 6, nullable = false)
    @Setter
    private String id;

    @Field(type = FieldType.Text)
    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Field(type = FieldType.Text)
    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "date_posted", nullable = false)
    private LocalDateTime datePosted;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", referencedColumnName = "id", nullable = false)
    private User author;

    @Enumerated(EnumType.STRING)
    @Column(name = "complexity", nullable = false, length = 100)
    private ArticleComplexity complexity;


    @Field(type = FieldType.Text)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "article_tags",
        schema = "articles_schema",
        joinColumns = @JoinColumn(name = "article_id", referencedColumnName = "id")
    )
    @Column(name = "tag")
    private List<String> tags = new ArrayList<>();

    // Relationships: cascade deletions
    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Comment> comments;

    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<AssetMetadata> assets;

    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ArticleRating> ratings;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "article_references",
        schema = "articles_schema",
        joinColumns = @JoinColumn(name = "article_id", referencedColumnName = "id"),
        inverseJoinColumns = @JoinColumn(name = "reference_id", referencedColumnName = "doi")
    )
    private List<ScientificArticle> references;

    public Article setTags(List<String> tags) {
        if (tags == null || tags.isEmpty())
            this.tags = new ArrayList<>();
        else
            this.tags = tags;
        return this;
    }

}


