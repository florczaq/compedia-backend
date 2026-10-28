package org.compedia.security.websocket;

import org.compedia.security.authentication.jwt.repositories.RefreshTokenRepository;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.security.authentication.jwt.services.TokenType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StompAuthenticationInterceptorTest {
    // base64, 48 bytes
    private static final String SECRET = "c2VjcmV0LWtleS1mb3Itcm9sZS10ZXN0cy0xMjM0NTY3ODkwYWJjZGVmZ2hpams=";

    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private StompAuthenticationInterceptor interceptor;
    private final MessageChannel channel = mock(MessageChannel.class);

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(3_600_000, 900_000, SECRET, mock(RefreshTokenRepository.class));
        userDetailsService = mock(UserDetailsService.class);
        interceptor = new StompAuthenticationInterceptor(jwtService, userDetailsService);
    }

    private static Message<byte[]> frame(StompCommand command, String authorization, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (authorization != null) accessor.addNativeHeader("Authorization", authorization);
        if (destination != null) accessor.setDestination(destination);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @DisplayName("Should attach the user of a valid access token to the CONNECT frame")
    @Test
    void authenticatesConnect() {
        when(userDetailsService.loadUserByUsername("u1"))
            .thenReturn(new User("u1", "", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
        var message = frame(StompCommand.CONNECT, "Bearer " + jwtService.generateToken("u1", TokenType.ACCESS), null);

        interceptor.preSend(message, channel);

        var accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        assertEquals("u1", accessor.getUser().getName());
    }

    @DisplayName("Should refuse a CONNECT without a token, with a refresh token, or for an unknown user")
    @Test
    void refusesBadConnect() {
        when(userDetailsService.loadUserByUsername(anyString())).thenThrow(new IllegalArgumentException("gone"));

        assertThrows(MessagingException.class, () -> interceptor.preSend(frame(StompCommand.CONNECT, null, null), channel));
        assertThrows(MessagingException.class,
            () -> interceptor.preSend(frame(StompCommand.CONNECT, "Bearer garbage", null), channel));
        assertThrows(MessagingException.class, () -> interceptor.preSend(
            frame(StompCommand.CONNECT, "Bearer " + jwtService.generateToken("u1", TokenType.REFRESH), null), channel));
        assertThrows(MessagingException.class, () -> interceptor.preSend(
            frame(StompCommand.CONNECT, "Bearer " + jwtService.generateToken("u1", TokenType.ACCESS), null), channel));
    }

    @DisplayName("Should only allow subscribing to per-user queues")
    @Test
    void restrictsSubscriptions() {
        interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/user/queue/messages"), channel);

        assertThrows(MessagingException.class,
            () -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/topic/messages"), channel));
        assertThrows(MessagingException.class,
            () -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, null), channel));
    }
}
