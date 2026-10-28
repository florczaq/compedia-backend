package org.compedia.security.websocket;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.security.authentication.jwt.services.TokenType;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP clients. Browsers can't set headers on a WebSocket handshake, so the access token is sent
 * as the {@code Authorization: Bearer <token>} header of the STOMP CONNECT frame instead. The user stays attached
 * to the WebSocket session, so later frames (SEND, SUBSCRIBE) carry it as their principal.
 */
@Component
@RequiredArgsConstructor
public class StompAuthenticationInterceptor implements ChannelInterceptor {
    private static final String USER_QUEUE_PREFIX = "/user/queue/";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    public Message<?> preSend (@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader("Authorization")));
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            // Only per-user queues; the broker's shared destinations would let anyone listen in
            String destination = accessor.getDestination();
            if (destination == null || !destination.startsWith(USER_QUEUE_PREFIX)) {
                throw new MessagingException("Subscribe to " + USER_QUEUE_PREFIX + "... only");
            }
        }
        return message;
    }

    private UsernamePasswordAuthenticationToken authenticate (String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new MessagingException("Missing Authorization header");
        }
        String token = authorization.substring(7);
        if (!jwtService.validateToken(token, TokenType.ACCESS)) {
            throw new MessagingException("Invalid or expired token");
        }
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(jwtService.getSubjectFromToken(token));
        } catch (RuntimeException e) {
            throw new MessagingException("Unknown user");
        }
        return new UsernamePasswordAuthenticationToken(user.getUsername(), null, user.getAuthorities());
    }
}
