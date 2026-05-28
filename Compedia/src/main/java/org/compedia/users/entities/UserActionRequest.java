package org.compedia.users.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.compedia.users.dto.UserActionRequestDTO;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_actions_requests", schema = "articles_schema")
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@Accessors(chain = true)
@SuppressWarnings("JpaDataSourceORMInspection")
public class UserActionRequest {
    @Id
    String id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    User user;

    @Pattern(regexp = "CHANGE_EMAIL|CHANGE_PASSWORD")
    String type;

    LocalDateTime expirationDate;

    @Transient
    public boolean notExpired() {
        return expirationDate.isBefore(LocalDateTime.now());
    }

    @Transient
    public UserActionRequestDTO toDTO() {
        return new UserActionRequestDTO(
            id,
            type
        );
    }

}


