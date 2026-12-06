package org.compedia.security.authentication.services;

import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.compedia.security.authentication.jwt.repositories.RefreshTokenRepository;
import org.compedia.security.authentication.jwt.services.JwtService;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.compedia.users.services.UsersService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceRoleTest {
    // 48 random bytes, base64
    private static final String SECRET = "c2VjcmV0LWtleS1mb3Itcm9sZS10ZXN0cy0xMjM0NTY3ODkwYWJjZGVmZ2hpams=";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UsersService usersService;

    private JwtService jwtService;
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(3_600_000, 900_000, SECRET, mock(RefreshTokenRepository.class));
        service = new AuthenticationService(
            userRepository, mock(RefreshTokenRepository.class), jwtService, passwordEncoder, usersService);
    }

    @DisplayName("Should register a @pk.edu.pl account as an unverified USER and send a confirmation email")
    @Test
    void registersUnverifiedUser() throws Exception {
        when(userRepository.findByEmail("anna@pk.edu.pl")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("pw")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> ((User) invocation.getArgument(0)).setId("u1"));

        var tokens = service.register("anna@pk.edu.pl", "pw", "Anna", true);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(Role.USER, saved.getValue().getRole());
        assertFalse(saved.getValue().isEmailVerified());
        assertEquals("USER", tokens.role());
        assertEquals("USER", jwtService.getAllClaimsFromToken(tokens.accessToken()).get("role", String.class));
        verify(usersService).sendEmailConfirmation(saved.getValue());
    }

    @DisplayName("Should still register the account when the confirmation email can't be sent")
    @Test
    void registersWhenEmailFails() throws Exception {
        when(userRepository.findByEmail("jan@student.pk.edu.pl")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("pw")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> ((User) invocation.getArgument(0)).setId("u2"));
        doThrow(new UnsuccessfulOperationException("Failed to send email, please try again later"))
            .when(usersService).sendEmailConfirmation(any(User.class));

        assertEquals("USER", service.register("jan@student.pk.edu.pl", "pw", "Jan", true).role());
    }

    @DisplayName("Should put the stored role in the tokens on login")
    @Test
    void loginUsesStoredRole() {
        User user = new User().setId("u3").setEmail("x@gmail.com").setPassword("hash").setRole(Role.ADMIN);
        when(userRepository.findByEmail("x@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("pw", "hash")).thenReturn(true);

        var tokens = service.login("x@gmail.com", "pw");

        assertEquals("ADMIN", tokens.role());
        assertEquals("ADMIN", jwtService.getAllClaimsFromToken(tokens.accessToken()).get("role", String.class));
    }
}
