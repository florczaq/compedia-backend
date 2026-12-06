package org.compedia.users.services;

import org.compedia.CompediaApplication;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.email.services.EmailService;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.users.entities.UserActionRequest;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsersServiceEmailConfirmationTest {
    private static final long DAY_MS = 86_400_000;

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserActionRequestRepository actionRepository;
    @Mock
    private EmailService emailService;

    private UsersService service;

    @BeforeEach
    void setUp() {
        service = new UsersService(userRepository, actionRepository, emailService, mock(PasswordEncoder.class));
        ReflectionTestUtils.setField(service, "requestTTL", 900_000);
        ReflectionTestUtils.setField(service, "confirmTTL", DAY_MS);
        ReflectionTestUtils.setField(service, "emailConfirmUrlPath", "/confirm-email");
        ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:3000");
    }

    private static User user(String email, Role role, boolean verified) {
        return new User().setId("u1").setName("Anna").setEmail(email).setRole(role).setEmailVerified(verified);
    }

    private static Authentication authenticationFor(String userId) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(userId);
        return authentication;
    }

    private static UserActionRequest confirmRequest(User user, LocalDateTime expiration) {
        return new UserActionRequest().setId("action1").setUser(user).setType("CONFIRM_EMAIL").setExpirationDate(expiration);
    }

    @DisplayName("Should save a 24 hour CONFIRM_EMAIL request and email its link")
    @Test
    void sendsConfirmation() throws Exception {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        when(actionRepository.save(any(UserActionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.sendEmailConfirmation(user);

        ArgumentCaptor<UserActionRequest> saved = ArgumentCaptor.forClass(UserActionRequest.class);
        verify(actionRepository).save(saved.capture());
        assertEquals("CONFIRM_EMAIL", saved.getValue().getType());
        Duration validFor = Duration.between(LocalDateTime.now(CompediaApplication.ZONE_ID), saved.getValue().getExpirationDate());
        assertTrue(validFor.toHours() >= 23 && validFor.toHours() <= 24);
        verify(emailService).sendEmail(
            eq("anna@pk.edu.pl"),
            eq("Confirm your email"),
            contains("http://localhost:3000/confirm-email/" + saved.getValue().getId()));
    }

    @DisplayName("Should mark the email verified and give the role from the email domain")
    @Test
    void confirmUpgradesRole() throws Exception {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        UserActionRequest request = confirmRequest(user, LocalDateTime.now(CompediaApplication.ZONE_ID).plusHours(1));
        when(actionRepository.findById("action1")).thenReturn(Optional.of(request));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        User confirmed = service.confirmEmail("action1");

        assertTrue(confirmed.isEmailVerified());
        assertEquals(Role.PROFESSOR, confirmed.getRole());
        verify(actionRepository).delete(request);
    }

    @DisplayName("Should not change a role that isn't USER when confirming")
    @Test
    void confirmKeepsAdmin() throws Exception {
        User user = user("boss@pk.edu.pl", Role.ADMIN, false);
        when(actionRepository.findById("action1"))
            .thenReturn(Optional.of(confirmRequest(user, LocalDateTime.now(CompediaApplication.ZONE_ID).plusHours(1))));
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        assertEquals(Role.ADMIN, service.confirmEmail("action1").getRole());
    }

    @DisplayName("Should reject an expired confirmation link")
    @Test
    void confirmRejectsExpired() {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        when(actionRepository.findById("action1"))
            .thenReturn(Optional.of(confirmRequest(user, LocalDateTime.now(CompediaApplication.ZONE_ID).minusMinutes(1))));

        assertThrows(EntityNotFoundException.class, () -> service.confirmEmail("action1"));
        verify(userRepository, never()).save(any());
    }

    @DisplayName("Should reject a link of another action type")
    @Test
    void confirmRejectsOtherType() {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        UserActionRequest passwordRequest = confirmRequest(user, LocalDateTime.now(CompediaApplication.ZONE_ID).plusMinutes(10))
            .setType("CHANGE_PASSWORD");
        when(actionRepository.findById("action1")).thenReturn(Optional.of(passwordRequest));

        assertThrows(IllegalArgumentCustomException.class, () -> service.confirmEmail("action1"));
    }

    @DisplayName("Should refuse to resend when the email is already confirmed")
    @Test
    void resendRefusedWhenVerified() throws Exception {
        when(userRepository.findById("u1")).thenReturn(Optional.of(user("anna@pk.edu.pl", Role.PROFESSOR, true)));

        var error = assertThrows(IllegalArgumentCustomException.class,
            () -> service.resendEmailConfirmation(authenticationFor("u1")));

        assertEquals("Email is already confirmed.", error.getMessage());
        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @DisplayName("Should refuse to resend within 5 minutes of the last email")
    @Test
    void resendRefusedTooSoon() throws Exception {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        LocalDateTime sentTwoMinutesAgo = LocalDateTime.now(CompediaApplication.ZONE_ID).plusHours(24).minusMinutes(2);
        when(actionRepository.findByUser_IdAndType("u1", "CONFIRM_EMAIL"))
            .thenReturn(List.of(confirmRequest(user, sentTwoMinutesAgo)));

        assertThrows(IllegalArgumentCustomException.class, () -> service.resendEmailConfirmation(authenticationFor("u1")));
        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @DisplayName("Should replace the old link and send a new one after 5 minutes")
    @Test
    void resendReplacesOldLink() throws Exception {
        User user = user("anna@pk.edu.pl", Role.USER, false);
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        LocalDateTime sentTenMinutesAgo = LocalDateTime.now(CompediaApplication.ZONE_ID).plusHours(24).minusMinutes(10);
        List<UserActionRequest> pending = List.of(confirmRequest(user, sentTenMinutesAgo));
        when(actionRepository.findByUser_IdAndType("u1", "CONFIRM_EMAIL")).thenReturn(pending);
        when(actionRepository.save(any(UserActionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.resendEmailConfirmation(authenticationFor("u1"));

        verify(actionRepository).deleteAll(pending);
        verify(emailService).sendEmail(eq("anna@pk.edu.pl"), eq("Confirm your email"), anyString());
    }
}
