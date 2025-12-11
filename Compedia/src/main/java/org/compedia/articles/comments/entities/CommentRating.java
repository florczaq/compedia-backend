package org.compedia.articles.comments.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class CommentRating {
    @Id
    private int id;
    private String userId;
    private boolean rating;
    private int commentId;
}
