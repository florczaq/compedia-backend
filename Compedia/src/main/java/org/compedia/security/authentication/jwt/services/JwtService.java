package org.compedia.security.authentication.jwt.services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.compedia.security.authentication.jwt.entities.RefreshToken;
import org.compedia.security.authentication.jwt.repositories.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Component
public class JwtService {
    
    private final long refreshTokenExpirationTime;
    private final long accessTokenExpirationTime;
    private final String secretKey;
    private final RefreshTokenRepository refreshTokenRepository;
    
    public JwtService (
      @Value("${security.jwt.refresh.token.expiration}") long refreshTokenExpirationTime,
      @Value("${security.jwt.access.token.expiration}") long accessTokenExpirationTime,
      @Value("${security.jwt.secret}") String secretKey,
      RefreshTokenRepository refreshTokenRepository
    ) {
        this.refreshTokenExpirationTime = refreshTokenExpirationTime;
        this.accessTokenExpirationTime = accessTokenExpirationTime;
        this.secretKey = secretKey;
        this.refreshTokenRepository = refreshTokenRepository;
    }
    
    public String generateToken (String uuid, TokenType tokenType) {
        return createToken(uuid, tokenType);
    }

    public String generateToken (String uuid, TokenType tokenType, String role) {
        return createToken(uuid, tokenType, Map.of("role", role));
    }
    
    public boolean validateToken (String token, TokenType expectedType) {
        try {
            //If token is invalid, extracting claims will throw an exception
            Claims claims = getAllClaimsFromToken(token);
            
            String subject = claims.getSubject();
            String type = claims.get("type", String.class);
            Date expiration = claims.getExpiration();
            
            boolean valid = subject != null
              && !subject.isBlank()
              && expiration != null
              && expiration.after(new Date())
              && expectedType.name().equals(type);
            
            // Rotated or revoked refresh tokens are deactivated in the database
            if (valid && expectedType == TokenType.REFRESH) {
                return refreshTokenRepository.findFirstByToken(token).map(RefreshToken::isActive).orElse(false);
            }
            return valid;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
    
    public Claims getAllClaimsFromToken (String token) {
        return Jwts.parser()
          .verifyWith(this.getSigningKey())
          .build()
          .parseSignedClaims(token)
          .getPayload();
    }
    
    public String getSubjectFromToken (String token) {
        return this.getAllClaimsFromToken(token).getSubject();
    }
    
    private SecretKey getSigningKey () {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
    
    private String createToken (String subject, TokenType type) {
        return createToken(subject, type, Map.of());
    }
    
    private String createToken (String subject, TokenType type, Map<String, Object> extraClaims) {
        long ttl = (type == TokenType.REFRESH) ? refreshTokenExpirationTime : accessTokenExpirationTime;
        String token = Jwts
          .builder()
          .subject(subject)
          .issuedAt(new Date())
          .expiration(Date.from(Instant.now().plusMillis(ttl)))
          .signWith(this.getSigningKey(), Jwts.SIG.HS256)
          .claims(extraClaims)
          .claim("type", type.name())
          .compact();
        
        if (type == TokenType.REFRESH) {
            refreshTokenRepository.save(
              new RefreshToken(
                null,
                token,
                subject,
                Date.from(Instant.now().plusMillis(ttl)).getTime(),
                true
              )
            );
        }
        
        
        return token;
    }
}

