package org.compedia.security.authentication.repositories;

import org.compedia.security.authentication.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {
}
