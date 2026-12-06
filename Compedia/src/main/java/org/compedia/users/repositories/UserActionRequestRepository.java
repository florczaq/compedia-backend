package org.compedia.users.repositories;

import org.compedia.users.entities.UserActionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserActionRequestRepository extends JpaRepository<UserActionRequest, String> {

    void deleteByExpirationDateBefore(LocalDateTime expirationDateBefore);

    List<UserActionRequest> findByUser_IdAndType(String userId, String type);
}
