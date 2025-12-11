package org.compedia.articles.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class ArticleAsset {
    @Id
    private int id;
    private String name;
    private String path;
    private int articleId;
}
