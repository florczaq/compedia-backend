package org.compedia.security.config;

import lombok.RequiredArgsConstructor;
import org.compedia.global.rateLimiter.RateLimiterREST;
import org.compedia.security.authentication.jwt.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@EnableWebSecurity
@EnableMethodSecurity
@Configuration
@RequiredArgsConstructor
public class WebSecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimiterREST rateLimiterREST;

    /** Comma-separated list of origins allowed to call the API from a browser. */
    @Value("${cors.allowed-origins:${frontend.base-url}}")
    private String allowedOrigins;

    /**
     * Registered in the security filter chain (see {@code http.cors}), so CORS headers are added
     * before the rate limiter runs and also appear on its 429 responses.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList();

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("*"));
        configuration.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth ->
                auth.requestMatchers("/auth/login", "/auth/register", "/auth/refresh", "/auth/logout", "/graphql").permitAll()
                    // Anyone can view an image, only signed-in users can upload one
                    .requestMatchers(HttpMethod.GET, "/api/v1/articles/assets/**").permitAll()
                    // Browsers can't send headers on a WebSocket handshake; STOMP CONNECT is authenticated instead
                    .requestMatchers("/api/chat/**").permitAll()
                    .anyRequest().authenticated()
            )
            .addFilterBefore(rateLimiterREST, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(jwtAuthenticationFilter, RateLimiterREST.class);
        return http.build();
    }
}
