package org.compedia.follows.services;

import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.follows.entities.Follow;
import org.compedia.follows.repositories.FollowRepository;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {
    @Mock
    private FollowRepository followRepository;
    @Mock
    private UserRepository userRepository;

    private FollowService followService;

    @BeforeEach
    void setUp() {
        followService = new FollowService(followRepository, userRepository);
    }

    private void usersExist() {
        when(userRepository.findFirstById("a")).thenReturn(Optional.of(new User().setId("a")));
        when(userRepository.findFirstById("b")).thenReturn(Optional.of(new User().setId("b")));
    }

    @DisplayName("Should save a follow when it does not exist yet")
    @Test
    void followSavesNewFollow() throws Exception {
        //given
        usersExist();
        when(followRepository.existsByFollowerIdAndFolloweeId("a", "b")).thenReturn(false);

        //when
        boolean result = followService.follow("a", "b");

        //then
        assertTrue(result);
        verify(followRepository).save(any(Follow.class));
    }

    @DisplayName("Should reject following yourself")
    @Test
    void followSelfIsRejected() {
        //when
        var ex = assertThrows(IllegalArgumentCustomException.class, () -> followService.follow("a", "a"));

        //then
        assertEquals("CANNOT_FOLLOW_SELF", ex.getErrorCode());
        verify(followRepository, never()).save(any());
    }

    @DisplayName("Should not save again when already following")
    @Test
    void followIsIdempotent() throws Exception {
        //given
        usersExist();
        when(followRepository.existsByFollowerIdAndFolloweeId("a", "b")).thenReturn(true);

        //when
        assertTrue(followService.follow("a", "b"));

        //then
        verify(followRepository, never()).save(any());
    }

    @DisplayName("Should swallow a unique-constraint race when the follow was created concurrently")
    @Test
    void followSurvivesConcurrentInsert() throws Exception {
        //given
        usersExist();
        when(followRepository.existsByFollowerIdAndFolloweeId("a", "b")).thenReturn(false, true);
        when(followRepository.save(any(Follow.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        //when / then
        assertTrue(followService.follow("a", "b"));
    }

    @DisplayName("Should fail when the user to follow does not exist")
    @Test
    void followUnknownUserFails() {
        //given
        when(userRepository.findFirstById("a")).thenReturn(Optional.of(new User().setId("a")));
        when(userRepository.findFirstById("missing")).thenReturn(Optional.empty());

        //when / then
        assertThrows(EntityNotFoundException.class, () -> followService.follow("a", "missing"));
        verify(followRepository, never()).save(any());
    }

    @DisplayName("Should delete the follow and succeed even when there was none")
    @Test
    void unfollowDeletes() throws Exception {
        //given
        when(userRepository.findFirstById("b")).thenReturn(Optional.of(new User().setId("b")));

        //when
        assertTrue(followService.unfollow("a", "b"));

        //then
        verify(followRepository).deleteByFollowerIdAndFolloweeId("a", "b");
    }

    @DisplayName("Should delegate counts and isFollowing to the repository")
    @Test
    void countsAndMembership() {
        //given
        when(followRepository.countByFolloweeId("b")).thenReturn(3L);
        when(followRepository.countByFollowerId("b")).thenReturn(5L);
        when(followRepository.existsByFollowerIdAndFolloweeId("a", "b")).thenReturn(true);

        //then
        assertEquals(3L, followService.countFollowers("b"));
        assertEquals(5L, followService.countFollowing("b"));
        assertTrue(followService.isFollowing("a", "b"));
    }
}
