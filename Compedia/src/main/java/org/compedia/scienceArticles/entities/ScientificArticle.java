package org.compedia.scienceArticles.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import org.hibernate.annotations.BatchSize;

import java.util.List;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@Table(name = "science_articles", schema = "articles_schema")
@Getter
@Setter
@SuppressWarnings("JpaDataSourceORMInspection")
public class ScientificArticle {
    @Id
    String doi;

    @Column(nullable = false)
    String title;

    @Column(nullable = false, columnDefinition = "text")
    String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @BatchSize(size = 50)
    @CollectionTable(name = "science_article_authors", schema = "articles_schema", joinColumns = @JoinColumn(name = "doi"))
    @Column(name = "author")
    List<String> authors;

    @Column(unique = true)
    String url;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "science_article_references",
        schema = "articles_schema",
        joinColumns = @JoinColumn(name = "doi"),
        inverseJoinColumns = @JoinColumn(name = "reference_doi")
    )
    List<ScientificArticle> references;

}
