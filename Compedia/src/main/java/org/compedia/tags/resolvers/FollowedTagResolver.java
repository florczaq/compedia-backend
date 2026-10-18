package org.compedia.tags.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.tags.services.FollowedTagService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class FollowedTagResolver {
    private final FollowedTagService followedTagService;

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean followTag(@Argument String tag, Authentication authentication)
        throws EntityNotFoundException, IllegalArgumentCustomException {
        return followedTagService.followTag(authentication.getName(), tag);
    }

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public boolean unfollowTag(@Argument String tag, Authentication authentication)
        throws IllegalArgumentCustomException {
        return followedTagService.unfollowTag(authentication.getName(), tag);
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public List<String> followedTags(Authentication authentication) {
        return followedTagService.getFollowedTags(authentication.getName());
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public PagedArticlesDTO followedTagsFeed(@Argument Integer page, @Argument Integer size, Authentication authentication) {
        return followedTagService.getFeed(authentication.getName(), page != null ? page : 0, size != null ? size : 20);
    }
}
