package org.compedia.global.config;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.security.websocket.StompAuthenticationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfiguration implements WebSocketMessageBrokerConfigurer {
    private final StompAuthenticationInterceptor stompAuthenticationInterceptor;

    @Override
    public void configureMessageBroker (@NonNull MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel (@NonNull ChannelRegistration registration) {
        registration.interceptors(stompAuthenticationInterceptor);
    }
    
    @Override
    public void registerStompEndpoints (@NonNull StompEndpointRegistry registry) {
        registry.addEndpoint("/api/chat").setAllowedOriginPatterns("*");
        registry.addEndpoint("/api/chat").setAllowedOriginPatterns("*").withSockJS();
    }
    
    
}
