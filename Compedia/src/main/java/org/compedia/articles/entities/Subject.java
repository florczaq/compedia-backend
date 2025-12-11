package org.compedia.articles.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Subject {
    @Id
    private int id;
    private String name;
}
