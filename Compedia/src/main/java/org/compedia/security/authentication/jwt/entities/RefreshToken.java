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
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;
    
    @Setter
    @Column(name = "token", nullable = false, unique = true)
    private String token;
    @Column(name = "email", nullable = false)
    private String email;
    
    @Column(name = "expiry_date", nullable = false)
    private long expiryDate;
}
