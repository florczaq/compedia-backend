package org.compedia.tags.resolvers;

import org.compedia.tags.services.FollowedTagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowedTagResolverTest {
    @Mock
    private FollowedTagService followedTagService;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private FollowedTagResolver resolver;

    @DisplayName("Should follow the tag on behalf of the authenticated user")
    @Test
    void followTagUsesCurrentUser() throws Exception {
        //given
        when(authentication.getName()).thenReturn("me");
        when(followedTagService.followTag("me", "cancer")).thenReturn(true);

        //when / then
        assertTrue(resolver.followTag("cancer", authentication));
    }

    @DisplayName("Should list the followed tags of the authenticated user")
    @Test
    void followedTagsUsesCurrentUser() {
        //given
        when(authentication.getName()).thenReturn("me");
        when(followedTagService.getFollowedTags("me")).thenReturn(List.of("cancer"));

        //when / then
        assertEquals(List.of("cancer"), resolver.followedTags(authentication));
    }

    @DisplayName("Should apply default paging to the feed when none is given")
    @Test
    void feedDefaultsPaging() {
        //given
        when(authentication.getName()).thenReturn("me");

        //when
        resolver.followedTagsFeed(null, null, authentication);

        //then
        verify(followedTagService).getFeed("me", 0, 20);
    }
}
