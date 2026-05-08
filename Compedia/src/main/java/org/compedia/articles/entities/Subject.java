package org.compedia.articles.entities;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "subjects", schema = "articles_schema")
@SuppressWarnings("JpaDataSourceORMInspection")
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private int id;
    
    @Column(name = "name", nullable = false)
    private String name;
}
