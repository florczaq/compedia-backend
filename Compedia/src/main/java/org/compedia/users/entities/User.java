package org.compedia.users.entities;

import org.compedia.CompediaApplication;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.compedia.users.dto.UserDTO;

import java.time.LocalDateTime;

@Entity
@Table(name = "users", schema = "articles_schema")
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "email", length = 200, nullable = false)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 200, nullable = false)
    private Role role;

    @Column(name = "date_created", columnDefinition = "timestamp(6) default now()")
    private LocalDateTime dateCreated;

    @Column(name = "terms_accepted", nullable = false, columnDefinition = "boolean not null default false")
    private boolean termsAccepted;

    @Column(name = "email_verified", nullable = false, columnDefinition = "boolean not null default false")
    private boolean emailVerified;

    @PrePersist
    void fillDateCreated() {
        if (dateCreated == null) {
            dateCreated = LocalDateTime.now(CompediaApplication.ZONE_ID);
        }
    }

    @Transient
    public UserDTO toDTO() {
        return new UserDTO(id, name, email, role.name(), dateCreated, termsAccepted, emailVerified);
    }

}
