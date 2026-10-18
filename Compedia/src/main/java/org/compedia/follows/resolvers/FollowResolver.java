package org.compedia.follows.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.follows.dto.PagedUsersDTO;
import org.compedia.follows.services.FollowService;
import org.compedia.users.dto.UserDTO;
import org.compedia.users.entities.User;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class FollowResolver {
    private final FollowService followService;

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean followUser(@Argument String userId, Authentication authentication)
        throws EntityNotFoundException, IllegalArgumentCustomException {
        return followService.follow(authentication.getName(), userId);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean unfollowUser(@Argument String userId, Authentication authentication) throws EntityNotFoundException {
        return followService.unfollow(authentication.getName(), userId);
    }

    @QueryMapping
    public PagedUsersDTO followers(@Argument String userId, @Argument Integer page, @Argument Integer size)
        throws EntityNotFoundException {
        return followService.getFollowers(userId, page != null ? page : 0, size != null ? size : 20);
    }

    @QueryMapping
    public PagedUsersDTO following(@Argument String userId, @Argument Integer page, @Argument Integer size)
        throws EntityNotFoundException {
        return followService.getFollowing(userId, page != null ? page : 0, size != null ? size : 20);
    }

    @SchemaMapping(typeName = "User", field = "followersCount")
    public long followersCount(Object source) {
        return followService.countFollowers(idOf(source));
    }

    @SchemaMapping(typeName = "User", field = "followingCount")
    public long followingCount(Object source) {
        return followService.countFollowing(idOf(source));
    }

    /** null for anonymous callers, who cannot follow anyone. */
    @SchemaMapping(typeName = "User", field = "isFollowing")
    public Boolean isFollowing(Object source, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return followService.isFollowing(authentication.getName(), idOf(source));
    }

    // Users come either as entities (authors, followers) or as DTOs (current user)
    private static String idOf(Object source) {
        if (source instanceof User user) return user.getId();
        if (source instanceof UserDTO user) return user.id();
        throw new IllegalArgumentException("Unsupported User source: " + source);
    }
}
