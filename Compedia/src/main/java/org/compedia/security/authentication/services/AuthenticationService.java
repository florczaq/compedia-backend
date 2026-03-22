package org.compedia.security.authentication.services;

import lombok.RequiredArgsConstructor;
import org.compedia.security.authentication.entities.Role;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.jwt.dto.TokenResponse;
import org.compedia.security.authentication.jwt.entities.RefreshToken;
import org.compedia.security.authentication.jwt.repositories.RefreshTokenRepository;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.security.authentication.jwt.services.TokenType;
import org.compedia.security.authentication.repositories.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

//todo custom exception handler for rest
@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    
    public TokenResponse register (String email, String password, String name) {
        if (userRepository.findFirstById(email).isPresent()) {
            throw new IllegalArgumentException("User with email " + email + " already exists");
        }
        
        var user = userRepository.save(
          new User(
            null,
            name,
            email,
            passwordEncoder.encode(password),
            Role.USER
          )
        );
        
        return this.generateTokensForUser(user.getId());
    }
    
    public TokenResponse login (String email, String password) {
        User user = userRepository.findFirstById(email)
          .orElseThrow(() -> new IllegalArgumentException("User with email " + email + " not found"));
        
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid password");
        }
        
        return this.generateTokensForUser(user.getId());
    }
    
    public TokenResponse refreshAccessToken (String refreshToken) {
        if (!jwtService.validateToken(refreshToken, TokenType.REFRESH)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        
        String uuid = jwtService.getAllClaimsFromToken(refreshToken).getSubject();
        
        deactivateRefreshToken(refreshToken);
        
        if (uuid == null || uuid.isBlank()) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        
        if (userRepository.findFirstById(uuid).isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }
        
        return this.generateTokensForUser(uuid);
    }
    
    private TokenResponse generateTokensForUser (String uuid) {
        return new TokenResponse(
          jwtService.generateToken(uuid, TokenType.ACCESS),
          jwtService.generateToken(uuid, TokenType.REFRESH)
        );
    }
    
    private void deactivateRefreshToken (String refreshToken) {
        refreshTokenRepository.findFirstByToken(refreshToken).ifPresent(token -> {
            token.setActive(false);
            refreshTokenRepository.save(token);
        });
    }
}
