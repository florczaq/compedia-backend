package org.compedia.users.services;

import jakarta.mail.MessagingException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.custom.UnsuccessfulOperationException;
import org.compedia.common.generator.IdGenerator;
import org.compedia.common.generator.enums.CHARACTERS;
import org.compedia.email.services.EmailService;
import org.compedia.email.utils.utils.MailMessages;
import org.compedia.users.entities.User;
import org.compedia.users.entities.UserActionRequest;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.compedia.users.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class UsersService {
    private final UserRepository userRepository;
    private final UserActionRequestRepository userActionRequestRepository;
    private final EmailService emailService;

    @Value("${user.actions.request.ttl}")
    private int requestTTL;

    @Value("${user.action.password.base-url}")
    private String passwordChangeBaseUrl;

    @Value("${user.action.email.base-url}")
    private String emailChangeBaseUrl;

    public User changeUsersName(String name, Authentication authentication) {
        User user = getUser(authentication);
        user.setName(name);
        return userRepository.save(user);
    }

    public void requestUsersEmailChange(Authentication authentication) throws UnsuccessfulOperationException {
        var user = getUser(authentication);

        this.sendUserActionRequest(
            user,
            "CHANGE_EMAIL",
            emailChangeBaseUrl,
            "Change email request",
            MailMessages.changeEmail(user.getName(), "%s")
        );
    }

    public void requestUsersPasswordChange(String email) throws UnsuccessfulOperationException {
        var user = userRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("User not found"));

        this.sendUserActionRequest(
            user,
            "CHANGE_PASSWORD",
            passwordChangeBaseUrl,
            "Password change request",
            MailMessages.changePassword(user.getName(), "%s")
        );
    }

    private void sendUserActionRequest(
        User user,
        String type,
        String baseUrl,
        String subject,
        String emailTemplateWithPlaceholder
    ) throws UnsuccessfulOperationException {
        String requestId = userActionRequestRepository.save(
            new UserActionRequest()
                .setId(IdGenerator.generateId(25, CHARACTERS.LOWERCASE_AND_UPPERCASE))
                .setUser(user)
                .setType(type)
                .setExpirationDate(java.time.LocalDateTime.now().plus(requestTTL, ChronoUnit.MILLIS))
        ).getId();

        String finalUrl = baseUrl + "/" + requestId;
        String emailBody = emailTemplateWithPlaceholder.formatted(finalUrl);

        try {
            emailService.sendEmail(user.getEmail(), subject, emailBody);
        } catch (MessagingException e) {
            throw new UnsuccessfulOperationException("Failed to send email, please try again later");
        }
    }

    public User getUser(Authentication authentication) {
        return this.getUser(authentication.getName());
    }

    public User getUser(String id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }


}
