package org.compedia.follows.repositories;

import org.compedia.follows.entities.Follow;
import org.compedia.users.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FollowRepository extends JpaRepository<Follow, Integer> {
    boolean existsByFollowerIdAndFolloweeId(String followerId, String followeeId);

    void deleteByFollowerIdAndFolloweeId(String followerId, String followeeId);

    long countByFolloweeId(String followeeId);

    long countByFollowerId(String followerId);

    @Query(value = "select f.follower from Follow f where f.followee.id = :userId",
        countQuery = "select count(f) from Follow f where f.followee.id = :userId")
    Page<User> findFollowersOf(String userId, Pageable pageable);

    @Query(value = "select f.followee from Follow f where f.follower.id = :userId",
        countQuery = "select count(f) from Follow f where f.follower.id = :userId")
    Page<User> findFollowedBy(String userId, Pageable pageable);

    @Query("select f.follower from Follow f where f.followee.id = :userId")
    List<User> findAllFollowersOf(String userId);
}
