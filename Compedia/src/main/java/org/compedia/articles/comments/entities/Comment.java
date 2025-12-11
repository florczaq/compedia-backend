package org.compedia.articles.comments.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class Comment {
    @Id
    private int id;
    private String content;
    private String userId;
    private LocalDateTime datePosted;
    private String articleId;
    private LocalDateTime edited;
}
