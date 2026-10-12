package org.compedia.global.rateLimiter;

import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.security.authentication.jwt.services.TokenType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimiterREST extends OncePerRequestFilter {
    
    private static final String GRAPHQL_PATH = "/graphql";
    
    private final ClientBuckets getBuckets;
    private final ClientBuckets postBuckets;
    
    /** Used to key the bucket on the signed-in user; null = always key on the client IP. */
    private final JwtService jwtService;

    public RateLimiterREST (int getLimit, int postLimit, long timeWindowMs) {
        this(getLimit, postLimit, timeWindowMs, null);
    }

    @Autowired
    public RateLimiterREST (
      @Value("${ratelimiter.requests.get.limit:100}") int getLimit,
      @Value("${ratelimiter.requests.post.limit:50}") int postLimit,
      @Value("${ratelimiter.timewindow:60000}") long timeWindowMs,
      JwtService jwtService
    ) {
        this.getBuckets = new ClientBuckets(getLimit, timeWindowMs);
        this.postBuckets = new ClientBuckets(postLimit, timeWindowMs);
        this.jwtService = jwtService;
    }

    /**
     * Requests with a valid access token are limited per user, so users behind one address (for example the
     * Next.js server) don't share a limit. Everything else is limited per client IP.
     */
    private String clientKey (HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (jwtService != null && header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                if (jwtService.validateToken(token, TokenType.ACCESS)) {
                    return "user:" + jwtService.getSubjectFromToken(token);
                }
            } catch (RuntimeException ignored) {
                // malformed token: fall back to the IP
            }
        }
        return request.getRemoteAddr();
    }
    
    @Override
    protected void doFilterInternal (
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        // GraphQL has its own, separate limiter (RateLimiterGraphQL)
        if (GRAPHQL_PATH.equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }
        
        String method = request.getMethod();
        ClientBuckets buckets = "POST".equals(method) ? postBuckets : getBuckets;
        Bucket bucket = buckets.forClient(clientKey(request));
        
        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
            return;
        }
        
        response.setStatus(429);
        response.getWriter().write("Rate limit exceeded. Please try again later.");
        
    }
}
