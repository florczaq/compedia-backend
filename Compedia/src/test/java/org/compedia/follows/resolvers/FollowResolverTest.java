package org.compedia.follows.resolvers;

import org.compedia.follows.services.FollowService;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowResolverTest {
    @Mock
    private FollowService followService;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private FollowResolver resolver;

    @DisplayName("Should follow on behalf of the authenticated user")
    @Test
    void followUserUsesCurrentUser() throws Exception {
        //given
        when(authentication.getName()).thenReturn("me");
        when(followService.follow("me", "other")).thenReturn(true);

        //when / then
        assertTrue(resolver.followUser("other", authentication));
    }

    @DisplayName("Should apply default paging when none is given")
    @Test
    void followersDefaultsPaging() throws Exception {
        //when
        resolver.followers("u1", null, null);

        //then
        verify(followService).getFollowers("u1", 0, 20);
    }

    @DisplayName("Should return null for isFollowing when the caller is anonymous")
    @Test
    void isFollowingIsNullForAnonymous() {
        //given
        var anonymous = new AnonymousAuthenticationToken("key", "anon", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

        //when / then
        assertNull(resolver.isFollowing(new User().setId("u1"), anonymous));
        assertNull(resolver.isFollowing(new User().setId("u1"), null));
        verifyNoInteractions(followService);
    }

    @DisplayName("Should report whether the authenticated user follows the given user")
    @Test
    void isFollowingForAuthenticatedUser() {
        //given
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("me");
        when(followService.isFollowing("me", "u1")).thenReturn(true);

        //when / then
        assertEquals(Boolean.TRUE, resolver.isFollowing(new User().setId("u1"), authentication));
    }
}
