package org.compedia.security.config;

import lombok.RequiredArgsConstructor;
import org.compedia.global.rateLimiter.RateLimiterREST;
import org.compedia.security.authentication.jwt.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@EnableWebSecurity
@Configuration
@RequiredArgsConstructor
public class WebSecurityConfig implements WebMvcConfigurer {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimiterREST rateLimiterREST;
    
    
    @Bean
    public PasswordEncoder passwordEncoder () {
        return new BCryptPasswordEncoder();
    }
    
    @Override
    public void addCorsMappings (CorsRegistry registry) {
        // TODO - Restrict allowed origins in production
        registry.addMapping("/**")
          .allowedOrigins("*")
          .allowedMethods("*")
          .allowedHeaders("*");
    }
    
    @Bean
    public SecurityFilterChain filterChain (HttpSecurity http) throws Exception {
        http
          .csrf(AbstractHttpConfigurer::disable)
          .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
          .authorizeHttpRequests((auth) ->
            //TODO endpoints for not authenticated users (e.g. for articles fetching)
            auth.requestMatchers("/auth/login", "/auth/register").permitAll()
              .anyRequest().authenticated()
          )
          .addFilterBefore(rateLimiterREST, UsernamePasswordAuthenticationFilter.class)
          .addFilterAfter(jwtAuthenticationFilter, RateLimiterREST.class);
        return http.build();
    }
}
