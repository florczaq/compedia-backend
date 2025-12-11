package org.compedia.articles.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import org.compedia.articles.enums.ArticleComplexity;

import java.time.LocalDateTime;

@Entity
public class Article {
    @Id
    private String id;
    private String title;
    private String content;
    private LocalDateTime datePosted;
    private String authorId;
    private ArticleComplexity complexity;
    private int subjectId;
    
}
