package org.compedia.notifications.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.notifications.dto.PagedNotificationsDTO;
import org.compedia.notifications.services.NotificationService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class NotificationResolver {
    private final NotificationService notificationService;

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public PagedNotificationsDTO notifications(@Argument Integer page, @Argument Integer size, Authentication authentication) {
        return notificationService.list(authentication.getName(), page != null ? page : 0, size != null ? size : 20);
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public long unreadNotificationCount(Authentication authentication) {
        return notificationService.unreadCount(authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean markNotificationRead(@Argument int id, Authentication authentication)
        throws EntityNotFoundException, ForbiddenOperationException {
        return notificationService.markRead(authentication.getName(), id);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public int markAllNotificationsRead(Authentication authentication) {
        return notificationService.markAllRead(authentication.getName());
    }
}
