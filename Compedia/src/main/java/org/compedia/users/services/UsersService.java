package org.compedia.users.services;

import jakarta.mail.MessagingException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.custom.IllegalArgumentCustomException;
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

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class UsersService {
    private final UserRepository userRepository;
    private final UserActionRequestRepository userActionRequestRepository;
    private final EmailService emailService;

    @Value("${user.actions.request.ttl}")
    private int requestTTL;

    @Value("${user.actions.password.urlpath}")
    private String passwordChangeUrlPath;

    @Value("${user.actions.email.urlpath}")
    private String emailChangeUrlPath;

    @Value("${frontend.base-url}")
    private String frontendUrl;


    public User changeUsersName(String name, Authentication authentication) {
        User user = getUser(authentication);
        user.setName(name);
        return userRepository.save(user);
    }

    public void requestUsersEmailChange(@Email String newEmail, Authentication authentication) throws UnsuccessfulOperationException {
        var user = getUser(authentication);

        this.sendUserActionRequest(
            user,
            "CHANGE_EMAIL",
            frontendUrl + emailChangeUrlPath,
            "Change email request",
            MailMessages.changeEmail(user.getName(), "{{url}}"),
            newEmail
        );
    }

    public void requestUsersPasswordChange(String email) throws UnsuccessfulOperationException {
        var user = userRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("User not found"));

        this.sendUserActionRequest(
            user,
            "CHANGE_PASSWORD",
            frontendUrl + passwordChangeUrlPath,
            "Password change request",
            MailMessages.changePassword(user.getName(), "{{url}}"),
            user.getEmail()
        );
    }

    private void sendUserActionRequest(
        User user,
        String type,
        String url,
        String subject,
        String emailTemplateWithPlaceholder,
        String email
    ) throws UnsuccessfulOperationException {
        var savedRequest = userActionRequestRepository.save(this.buildRequest(user, type, email));

        String finalUrl = url + "/" + savedRequest.getId();
        String emailBody = emailTemplateWithPlaceholder.replace("{{url}}", finalUrl);

        try {
            emailService.sendEmail(email, subject, emailBody);
        } catch (MessagingException e) {
            throw new UnsuccessfulOperationException("Failed to send email, please try again later");
        }
    }

    public UserActionRequest getActionDetails(String actionId) {
        var action = userActionRequestRepository.findById(actionId).orElseThrow(() -> new EntityNotFoundException("Invalid action id. Request doesn't exist"));
        if (action.notExpired()) {
            throw new EntityNotFoundException("Request has expired");
        }
        return action;
    }

    public User getUser(Authentication authentication) {
        return this.getUser(authentication.getName());
    }

    public User getUser(String id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }

    public User changeUsersPassword(String password, String actionId) throws IllegalArgumentCustomException {
        validateNotEmpty(password, "Password");
        return applyUserAction(actionId, "CHANGE_PASSWORD", user -> user.setPassword(password));
    }

    public User changeUsersEmail(String email, String code) throws IllegalArgumentCustomException {
        validateNotEmpty(email, "Email");
        return applyUserAction(code, "CHANGE_EMAIL", user -> user.setEmail(email));
    }


    private UserActionRequest buildRequest(User user, String type, String email) {
        var newRequest = new UserActionRequest()
            .setId(IdGenerator.generateId(25, CHARACTERS.LOWERCASE_AND_UPPERCASE))
            .setUser(user)
            .setType(type)
            .setExpirationDate(LocalDateTime.now().plus(requestTTL, ChronoUnit.MILLIS));

        if ("CHANGE_EMAIL".equals(type)) {
            newRequest.addData("newEmail", email);
        }

        return newRequest;
    }

    private void validateNotEmpty(String value, String fieldName) throws IllegalArgumentCustomException {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentCustomException(fieldName + " cannot be empty.");
        }
    }

    private User applyUserAction(
        String actionId,
        String expectedType,
        Consumer<User> updateMethod
    ) throws IllegalArgumentCustomException {

        var action = userActionRequestRepository
            .findById(actionId)
            .orElseThrow(() -> new EntityNotFoundException("Invalid action id. Request doesn't exist"));

        if (!expectedType.equals(action.getType())) {
            throw new IllegalArgumentCustomException("Invalid action id. Request type mismatch");
        }

        var user = userRepository
            .findById(action.getUser().getId())
            .orElseThrow(() -> new EntityNotFoundException("User not found"));

        updateMethod.accept(user);
        userActionRequestRepository.delete(action);
        return userRepository.save(user);
    }


}
