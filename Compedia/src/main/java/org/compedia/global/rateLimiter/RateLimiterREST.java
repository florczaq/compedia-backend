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
import java.time.Duration;

@Component
public class RateLimiterREST extends OncePerRequestFilter {
    
    private final Bucket getBucket;
    private final Bucket postBucket;
    
    public RateLimiterREST (
      @Value("${ratelimiter.requests.get.limit:100}") int getLimit,
      @Value("${ratelimiter.requests.post.limit:50}") int postLimit,
      @Value("${ratelimiter.timewindow:60000}") long timeWindowMs
    ) {
        
        this.getBucket = Bucket
          .builder()
          .addLimit(limit -> limit.capacity(getLimit).refillGreedy(getLimit, Duration.ofMillis(timeWindowMs)))
          .build();
        
        this.postBucket = Bucket
          .builder()
          .addLimit(limit -> limit.capacity(postLimit).refillGreedy(postLimit, Duration.ofMillis(timeWindowMs)))
          .build();
    }
    
    @Override
    protected void doFilterInternal (
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String method = request.getMethod();
        
        
        Bucket bucket = method.equals("POST") ? postBucket : getBucket;
        
        
        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
            return;
        }
        
        response.setStatus(429);
        response.getWriter().write("Rate limit exceeded. Please try again later.");
        
    }
}
