package org.compedia.articles.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class ArticleRating {
    @Id
    private int id;
    private String userId;
    private boolean rating;
    private String articleId;
}
