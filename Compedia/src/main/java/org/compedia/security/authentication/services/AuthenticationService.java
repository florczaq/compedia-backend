package org.compedia.security.authentication.services;

import org.compedia.CompediaApplication;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.compedia.security.authentication.exceptions.AuthenticationFailedException;
import org.compedia.security.authentication.exceptions.UserAlreadyExistsException;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.security.authentication.jwt.dto.TokenResponse;
import org.compedia.security.authentication.jwt.repositories.RefreshTokenRepository;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.security.authentication.jwt.services.TokenType;
import org.compedia.users.repositories.UserRepository;
import org.compedia.users.services.UsersService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService implements UserDetailsService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UsersService usersService;
    
    public TokenResponse register (String email, String password, String name, boolean termsAccepted) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new UserAlreadyExistsException("An account with this email already exists");
        }
        
        var user = userRepository.save(
          new User(
            null,
            name,
            email,
            passwordEncoder.encode(password),
            Role.USER,
            LocalDateTime.now(CompediaApplication.ZONE_ID),
            termsAccepted,
            false
          )
        );

        try {
            usersService.sendEmailConfirmation(user);
        } catch (UnsuccessfulOperationException e) {
            log.warn("Could not send confirmation email to user {}", user.getId(), e);
        }

        return this.generateTokensForUser(user);
    }

    public TokenResponse login (String email, String password) {
        User user = userRepository.findByEmail(email)
          .orElseThrow(() -> new AuthenticationFailedException("Invalid email or password"));
        
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new AuthenticationFailedException("Invalid email or password");
        }
        
        return this.generateTokensForUser(user);
    }

    public TokenResponse refreshAccessToken (String refreshToken) {
        if (!jwtService.validateToken(refreshToken, TokenType.REFRESH)) {
            throw new AuthenticationFailedException("Invalid refresh token");
        }
        
        String uuid = jwtService.getAllClaimsFromToken(refreshToken).getSubject();

        deactivateRefreshToken(refreshToken);

        if (uuid == null || uuid.isBlank()) {
            throw new AuthenticationFailedException("Invalid refresh token");
        }

        User user = userRepository.findFirstById(uuid)
          .orElseThrow(() -> new AuthenticationFailedException("Invalid refresh token"));

        return this.generateTokensForUser(user);
    }
    
    /**
     * Revokes a refresh token. Unknown or already revoked tokens are ignored, so logout is idempotent.
     */
    public void logout (String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            deactivateRefreshToken(refreshToken);
        }
    }
    
    private TokenResponse generateTokensForUser (User user) {
        String role = user.getRole().name();
        return new TokenResponse(
          jwtService.generateToken(user.getId(), TokenType.ACCESS, role),
          jwtService.generateToken(user.getId(), TokenType.REFRESH, role),
          role
        );
    }
    
    private void deactivateRefreshToken (String refreshToken) {
        refreshTokenRepository.findFirstByToken(refreshToken).ifPresent(token -> {
            token.setActive(false);
            refreshTokenRepository.save(token);
        });
    }
    
    /**
     * Spring Security method to load user details by uuid (used as username)
     */
    @Override
    public UserDetails loadUserByUsername (String uuid) throws UsernameNotFoundException {
        var user = userRepository.findFirstById(uuid)
          .orElseThrow(() -> new IllegalArgumentException("User with id " + uuid + " not found"));
        
        
        return new org.springframework.security.core.userdetails.User(
          user.getId(), user.getPassword(), List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
    }
    
    public User getUserByUuid (String uuid) {
        return userRepository.findFirstById(uuid)
          .orElseThrow(() -> new IllegalArgumentException("User with id " + uuid + " not found"));
    }
    
}
