package org.compedia.tags.services;

import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.compedia.articles.dto.PagedArticlesDTO;
import org.compedia.articles.mappers.ArticlesMapper;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.tags.entities.FollowedTag;
import org.compedia.tags.repositories.FollowedTagRepository;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FollowedTagService {
    private static final int MAX_TAG_LENGTH = 30;
    private static final int MAX_PAGE_SIZE = 100;

    private final FollowedTagRepository followedTagRepository;
    private final ArticleRepository articleRepository;
    private final UserRepository userRepository;

    public boolean followTag(@NonNull String userId, @NonNull String tag)
        throws EntityNotFoundException, IllegalArgumentCustomException {
        String normalized = normalize(tag);
        User user = userRepository.findFirstById(userId)
            .orElseThrow(() -> new EntityNotFoundException("User with id: [" + userId + "] does not exist."));

        if (!followedTagRepository.existsByUserIdAndTag(userId, normalized)) {
            try {
                followedTagRepository.save(new FollowedTag(user, normalized));
            } catch (DataIntegrityViolationException e) {
                if (!followedTagRepository.existsByUserIdAndTag(userId, normalized)) throw e;
            }
        }
        return true;
    }

    @Transactional
    public boolean unfollowTag(@NonNull String userId, @NonNull String tag) throws IllegalArgumentCustomException {
        followedTagRepository.deleteByUserIdAndTag(userId, normalize(tag));
        return true;
    }

    public List<String> getFollowedTags(@NonNull String userId) {
        return followedTagRepository.findTagsByUserId(userId);
    }

    public PagedArticlesDTO getFeed(@NonNull String userId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        List<String> tags = followedTagRepository.findTagsByUserId(userId);
        if (tags.isEmpty()) return new PagedArticlesDTO(List.of(), safePage, safeSize, 0, 0);
        return ArticlesMapper.toPagedArticlesDTO(
            articleRepository.findByAnyTagIgnoreCase(tags, PageRequest.of(safePage, safeSize)));
    }

    private static String normalize(String tag) throws IllegalArgumentCustomException {
        String normalized = tag.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > MAX_TAG_LENGTH) {
            throw new IllegalArgumentCustomException(
                "Tag must be between 1 and " + MAX_TAG_LENGTH + " characters.", "INVALID_TAG");
        }
        return normalized;
    }
}
