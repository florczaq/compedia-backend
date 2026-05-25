package org.compedia.users.repositories;

import org.compedia.users.entities.UserActionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserActionRequestRepository extends JpaRepository<UserActionRequest, String> {
}
