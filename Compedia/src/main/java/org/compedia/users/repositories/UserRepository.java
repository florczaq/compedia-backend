package org.compedia.users.repositories;

import org.compedia.users.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findFirstById (String id);
    
    
    Optional<User> findByEmail (String email);
}
