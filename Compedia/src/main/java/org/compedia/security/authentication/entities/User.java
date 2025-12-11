package org.compedia.security.authentication.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class User {
    @Id
    private String id;
    private String name;
    private String email;
    private String password;
    private Role role;
}
