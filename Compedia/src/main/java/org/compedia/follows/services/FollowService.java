package org.compedia.follows.services;

import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.follows.dto.PagedUsersDTO;
import org.compedia.follows.entities.Follow;
import org.compedia.follows.repositories.FollowRepository;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class FollowService {
    private static final int MAX_PAGE_SIZE = 100;

    private final FollowRepository followRepository;
    private final UserRepository userRepository;

    /** Idempotent: following someone already followed is a no-op. */
    public boolean follow(@NonNull String followerId, @NonNull String followeeId)
        throws EntityNotFoundException, IllegalArgumentCustomException {
        if (followerId.equals(followeeId)) {
            throw new IllegalArgumentCustomException("You cannot follow yourself.", "CANNOT_FOLLOW_SELF");
        }
        User follower = findUser(followerId);
        User followee = findUser(followeeId);

        if (!followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId)) {
            try {
                followRepository.save(new Follow(follower, followee));
            } catch (DataIntegrityViolationException e) {
                // A concurrent request created the same follow first
                if (!followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId)) throw e;
            }
        }
        return true;
    }

    /** Idempotent: unfollowing someone who is not followed is a no-op. */
    @Transactional
    public boolean unfollow(@NonNull String followerId, @NonNull String followeeId) throws EntityNotFoundException {
        findUser(followeeId);
        followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId);
        return true;
    }

    public PagedUsersDTO getFollowers(@NonNull String userId, int page, int size) throws EntityNotFoundException {
        findUser(userId);
        return toDTO(followRepository.findFollowersOf(userId, pageRequest(page, size)));
    }

    public PagedUsersDTO getFollowing(@NonNull String userId, int page, int size) throws EntityNotFoundException {
        findUser(userId);
        return toDTO(followRepository.findFollowedBy(userId, pageRequest(page, size)));
    }

    public long countFollowers(@NonNull String userId) {
        return followRepository.countByFolloweeId(userId);
    }

    public long countFollowing(@NonNull String userId) {
        return followRepository.countByFollowerId(userId);
    }

    public boolean isFollowing(@NonNull String followerId, @NonNull String followeeId) {
        return followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId);
    }

    private User findUser(String id) throws EntityNotFoundException {
        return userRepository.findFirstById(id)
            .orElseThrow(() -> new EntityNotFoundException("User with id: [" + id + "] does not exist."));
    }

    private static PageRequest pageRequest(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), Sort.by("id").descending());
    }

    private static PagedUsersDTO toDTO(Page<User> page) {
        return new PagedUsersDTO(
            page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
