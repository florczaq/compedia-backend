package org.compedia.users.services;

import org.compedia.CompediaApplication;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.compedia.common.generator.IdGenerator;
import org.compedia.common.generator.enums.CHARACTERS;
import org.compedia.email.services.EmailService;
import org.compedia.email.utils.utils.MailMessages;
import org.compedia.follows.dto.PagedUsersDTO;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.users.entities.UserActionRequest;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.compedia.users.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.mail.MailException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class UsersService {
    private static final int MAX_SEARCH_PAGE_SIZE = 100;
    private static final long CONFIRMATION_RESEND_COOLDOWN_MS = 5 * 60 * 1000;

    private final UserRepository userRepository;
    private final UserActionRequestRepository userActionRequestRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${user.actions.request.ttl}")
    private int requestTTL;

    @Value("${user.actions.password.urlpath}")
    private String passwordChangeUrlPath;

    @Value("${user.actions.email.urlpath}")
    private String emailChangeUrlPath;

    @Value("${user.actions.confirm.urlpath}")
    private String emailConfirmUrlPath;

    @Value("${user.actions.confirm.ttl}")
    private long confirmTTL;

    @Value("${frontend.base-url}")
    private String frontendUrl;

    public void sendEmailConfirmation(User user) throws UnsuccessfulOperationException {
        this.sendUserActionRequest(
            user,
            "CONFIRM_EMAIL",
            frontendUrl + emailConfirmUrlPath,
            "Confirm your email",
            MailMessages.confirmEmail(user.getName(), "{{url}}"),
            user.getEmail()
        );
    }

    public void resendEmailConfirmation(Authentication authentication)
        throws EntityNotFoundException, IllegalArgumentCustomException, UnsuccessfulOperationException {
        var user = getUser(authentication);
        if (user.isEmailVerified()) {
            throw new IllegalArgumentCustomException("Email is already confirmed.", "EMAIL_ALREADY_CONFIRMED");
        }

        var pending = userActionRequestRepository.findByUser_IdAndType(user.getId(), "CONFIRM_EMAIL");
        var now = LocalDateTime.now(CompediaApplication.ZONE_ID);
        boolean sentRecently = pending.stream().anyMatch(request -> request.getExpirationDate()
            .minus(confirmTTL - CONFIRMATION_RESEND_COOLDOWN_MS, ChronoUnit.MILLIS)
            .isAfter(now));
        if (sentRecently) {
            throw new IllegalArgumentCustomException(
                "A confirmation email was sent recently. Please wait a few minutes before requesting another one.",
                "CONFIRMATION_RECENTLY_SENT"
            );
        }

        userActionRequestRepository.deleteAll(pending);
        sendEmailConfirmation(user);
    }

    public User confirmEmail(String actionId) throws IllegalArgumentCustomException, EntityNotFoundException {
        return applyUserAction(actionId, "CONFIRM_EMAIL", (user, action) -> {
            user.setEmailVerified(true);
            if (user.getRole() == Role.USER) {
                user.setRole(Role.fromEmail(user.getEmail()));
            }
        });
    }


    public User changeUsersName(String name, Authentication authentication) throws IllegalArgumentCustomException, EntityNotFoundException {
        validateNotBlank(name, "Name");
        User user = getUser(authentication);
        user.setName(name.trim());
        return userRepository.save(user);
    }

    public void requestUsersEmailChange(@Email String newEmail, Authentication authentication) throws UnsuccessfulOperationException, EntityNotFoundException {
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

    public void requestUsersPasswordChange(Authentication authentication) throws UnsuccessfulOperationException, EntityNotFoundException {
        var user = getUser(authentication);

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
        } catch (MessagingException | MailException e) {
            throw new UnsuccessfulOperationException("Failed to send email, please try again later");
        }
    }

    public UserActionRequest getActionDetails(String actionId) throws EntityNotFoundException {
        var action = userActionRequestRepository.findById(actionId).orElseThrow(() -> new EntityNotFoundException("Invalid action id. Request doesn't exist"));
        if (!action.notExpired()) {
            throw new EntityNotFoundException("Request has expired");
        }
        return action;
    }

    public User getUser(Authentication authentication) throws EntityNotFoundException {
        return this.getUser(authentication.getName());
    }

    public User getUser(String id) throws EntityNotFoundException {
        return userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }

    /**
     * Name search with an optional role filter. A blank search matches everyone; an unknown role is rejected.
     */
    public PagedUsersDTO searchUsers(String search, String role, int page, int size) throws IllegalArgumentCustomException {
        Role roleFilter = null;
        if (role != null && !role.isBlank()) {
            try {
                roleFilter = Role.valueOf(role.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentCustomException("Unknown role: " + role);
            }
        }
        String escaped = (search == null ? "" : search.trim().toLowerCase())
            .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        var pageRequest = PageRequest.of(
            Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SEARCH_PAGE_SIZE), Sort.by("name").ascending().and(Sort.by("id")));
        Page<User> found = userRepository.searchByName("%" + escaped + "%", roleFilter, pageRequest);
        return new PagedUsersDTO(
            found.getContent(), found.getNumber(), found.getSize(), found.getTotalElements(), found.getTotalPages());
    }

    public User changeUsersPassword(String password, String actionId) throws IllegalArgumentCustomException, EntityNotFoundException {
        validateNotEmpty(password, "Password");
        return applyUserAction(actionId, "CHANGE_PASSWORD", (user, action) ->
            user.setPassword(passwordEncoder.encode(password)));
    }

    /**
     * Applies a pending e-mail change. The address stored with the request is used;
     * {@code email}, when given, must match it.
     */
    public User changeUsersEmail(String email, String code) throws IllegalArgumentCustomException, EntityNotFoundException {
        return applyUserAction(code, "CHANGE_EMAIL", (user, action) -> {
            String newEmail = action.getData().get("newEmail");
            if (newEmail == null || newEmail.isBlank()) {
                throw new IllegalArgumentCustomException("Request doesn't contain a new email.");
            }
            if (email != null && !email.isBlank() && !email.equalsIgnoreCase(newEmail)) {
                throw new IllegalArgumentCustomException("Email doesn't match the request.");
            }
            var existing = userRepository.findByEmail(newEmail);
            if (existing.isPresent() && !existing.get().getId().equals(user.getId())) {
                throw new IllegalArgumentCustomException("This email address is already taken.", "EMAIL_TAKEN");
            }
            user.setEmail(newEmail);
        });
    }


    private UserActionRequest buildRequest(User user, String type, String email) {
        var newRequest = new UserActionRequest()
            .setId(IdGenerator.generateId(25, CHARACTERS.LOWERCASE_AND_UPPERCASE))
            .setUser(user)
            .setType(type)
            .setExpirationDate(LocalDateTime.now(CompediaApplication.ZONE_ID)
                .plus("CONFIRM_EMAIL".equals(type) ? confirmTTL : requestTTL, ChronoUnit.MILLIS));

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

    private void validateNotBlank(String value, String fieldName) throws IllegalArgumentCustomException {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentCustomException(fieldName + " cannot be blank.");
        }
    }

    private User applyUserAction(
        String actionId,
        String expectedType,
        UserActionHandler handler
    ) throws IllegalArgumentCustomException, EntityNotFoundException {

        var action = userActionRequestRepository
            .findById(actionId)
            .orElseThrow(() -> new EntityNotFoundException("Invalid action id. Request doesn't exist"));

        if (!expectedType.equals(action.getType())) {
            throw new IllegalArgumentCustomException("Invalid action id. Request type mismatch");
        }

        if (!action.notExpired()) {
            throw new EntityNotFoundException("Request has expired");
        }

        var user = userRepository
            .findById(action.getUser().getId())
            .orElseThrow(() -> new EntityNotFoundException("User not found"));

        handler.apply(user, action);
        userActionRequestRepository.delete(action);
        return userRepository.save(user);
    }

    @FunctionalInterface
    private interface UserActionHandler {
        void apply(User user, UserActionRequest action) throws IllegalArgumentCustomException;
    }
}
