package org.compedia.reset_password;

import io.github.cdimascio.dotenv.Dotenv;
import org.compedia.email.services.EmailService;
import org.compedia.users.entities.User;
import org.compedia.users.entities.UserActionRequest;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.compedia.users.repositories.UserRepository;
import org.compedia.users.services.UsersService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@Profile("test")
class ResetPasswordFlowTest {

    // -----------------------------
    // Constants for repeated values
    // -----------------------------
    private static final String USER_ID = "USER123";
    private static final String USER_NAME = "Mikołaj";
    private static final String OLD_PASSWORD = "oldPass";
    private static final String NEW_PASSWORD = "newPass123";

    private static final String FRONTEND_URL = "http://localhost:3000";
    private static final String PASSWORD_PATH = "/reset-password";

    private static final String SUBJECT_PASSWORD = "Password change request";

    // -----------------------------
    // Mocks
    // -----------------------------
    private UserRepository userRepository;
    private UserActionRequestRepository actionRepository;
    private EmailService emailService;
    private UsersService usersService;

    /** Address that receives the test emails, from TEST_EMAIL in .env */
    private String userEmail;

    @BeforeEach
    void setup() {
        Dotenv dotenv = Dotenv.load();
        userEmail = dotenv.get("TEST_EMAIL");
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost("ssl0.ovh.net");
        sender.setPort(587);
        sender.setUsername("noreply@compedia.pl");
        sender.setPassword(dotenv.get("EMAIL_PASSWORD"));

        userRepository = mock(UserRepository.class);
        actionRepository = mock(UserActionRequestRepository.class);

        // REAL email service, but wrapped in a spy
        emailService = spy(new EmailService(sender, "noreply@compedia.pl"));

        usersService = new UsersService(
            userRepository,
            actionRepository,
            emailService,
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
        );

        setField(usersService, "requestTTL", 60000);
        setField(usersService, "passwordChangeUrlPath", PASSWORD_PATH);
        setField(usersService, "emailChangeUrlPath", "/change-email");
        setField(usersService, "frontendUrl", FRONTEND_URL);
    }

    private void setField(Object target, String field, Object value) {
        try {
            var f = target.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception ignored) {
            // Ignore
        }
    }

    // -----------------------------
    // Full reset password flow test
    // -----------------------------
    @Test
    void testResetPasswordFlow() throws Exception {

        // GIVEN — existing user
        User user = new User()
            .setId(USER_ID)
            .setEmail(userEmail)
            .setPassword(OLD_PASSWORD)
            .setName(USER_NAME);

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        var authentication = mock(org.springframework.security.core.Authentication.class);
        when(authentication.getName()).thenReturn(USER_ID);

        // Capture saved request
        ArgumentCaptor<UserActionRequest> requestCaptor =
            ArgumentCaptor.forClass(UserActionRequest.class);

        when(actionRepository.save(any(UserActionRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // WHEN — user requests password reset
        usersService.requestUsersPasswordChange(authentication);

        // THEN — verify request saved
        verify(actionRepository).save(requestCaptor.capture());
        UserActionRequest savedRequest = requestCaptor.getValue();

        assertEquals("CHANGE_PASSWORD", savedRequest.getType());
        assertEquals(USER_ID, savedRequest.getUser().getId());
        assertTrue(savedRequest.getExpirationDate().isAfter(LocalDateTime.now()));

        // Verify email sent
        ArgumentCaptor<String> emailBodyCaptor = ArgumentCaptor.forClass(String.class);

        verify(emailService).sendEmail(
            eq(userEmail),
            eq(SUBJECT_PASSWORD),
            emailBodyCaptor.capture()
        );


        String emailBody = emailBodyCaptor.getValue();
        assertTrue(emailBody.contains(FRONTEND_URL + PASSWORD_PATH + "/" + savedRequest.getId()));

        // WHEN — user completes password reset
        when(actionRepository.findById(savedRequest.getId()))
            .thenReturn(Optional.of(savedRequest));

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        User updated = usersService.changeUsersPassword(NEW_PASSWORD, savedRequest.getId());

        // THEN — user updated
        assertTrue(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
            .matches(NEW_PASSWORD, updated.getPassword()));

        // AND — request deleted
        verify(actionRepository).delete(savedRequest);
    }




}
