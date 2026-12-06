package org.compedia.users.entities;

import org.compedia.CompediaApplication;
import jakarta.persistence.*;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.compedia.users.dto.UserActionRequestDTO;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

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

    @Pattern(regexp = "CHANGE_EMAIL|CHANGE_PASSWORD|CONFIRM_EMAIL")
    String type;

    LocalDateTime expirationDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "data", columnDefinition = "jsonb")
    Map<String, String> data = new HashMap<>();

    @Transient
    public boolean notExpired() {
        return expirationDate.isAfter(LocalDateTime.now(CompediaApplication.ZONE_ID));
    }

    @Transient
    public UserActionRequest addData(String key, String value) {
        data.put(key, value);
        return this;
    }

    @Transient
    public UserActionRequestDTO toDTO() {
        return new UserActionRequestDTO(
            id,
            type
        );

    }

}


