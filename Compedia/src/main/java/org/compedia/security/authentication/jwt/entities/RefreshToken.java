package org.compedia.security.authentication.jwt.entities;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "refresh_tokens", schema = "security")
@SuppressWarnings("JpaDataSourceORMInspection")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    
    @Setter
    @Column(name = "token", nullable = false, length = 1000)
    private String token;
    @Column(name = "uuid", nullable = false)
    private String uuid;
    
    @Column(name = "expiry_date", nullable = false)
    private long expiryDate;

    @Column(name = "active", nullable = false)
    @Setter
    private boolean active = true;
}
