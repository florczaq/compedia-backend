package org.compedia.global.rateLimiter;

import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimiterREST extends OncePerRequestFilter {
    
    private static final String GRAPHQL_PATH = "/graphql";
    
    private final ClientBuckets getBuckets;
    private final ClientBuckets postBuckets;
    
    public RateLimiterREST (
      @Value("${ratelimiter.requests.get.limit:100}") int getLimit,
      @Value("${ratelimiter.requests.post.limit:50}") int postLimit,
      @Value("${ratelimiter.timewindow:60000}") long timeWindowMs
    ) {
        this.getBuckets = new ClientBuckets(getLimit, timeWindowMs);
        this.postBuckets = new ClientBuckets(postLimit, timeWindowMs);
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
        Bucket bucket = buckets.forClient(request.getRemoteAddr());
        
        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
            return;
        }
        
        response.setStatus(429);
        response.getWriter().write("Rate limit exceeded. Please try again later.");
        
    }
}
