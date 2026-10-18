package org.compedia.tags.repositories;

import org.compedia.tags.entities.FollowedTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FollowedTagRepository extends JpaRepository<FollowedTag, Integer> {
    boolean existsByUserIdAndTag(String userId, String tag);

    void deleteByUserIdAndTag(String userId, String tag);

    @Query("select f.tag from FollowedTag f where f.user.id = :userId order by f.tag")
    List<String> findTagsByUserId(String userId);
}
