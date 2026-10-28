package org.compedia.users.repositories;

import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findFirstById (String id);
    
    
    Optional<User> findByEmail (String email);

    /**
     * Case-insensitive substring search over user names, optionally limited to one role.
     * E-mail addresses are deliberately not searched because they are hidden from other users.
     *
     * @param pattern a LIKE pattern in which '\\' is the escape character
     * @param role    only users with this role, or null for any role
     */
    @Query("""
        SELECT u FROM User u
        WHERE LOWER(u.name) LIKE :pattern ESCAPE '\\'
          AND (:role IS NULL OR u.role = :role)
        """)
    Page<User> searchByName (@Param("pattern") String pattern, @Param("role") Role role, Pageable pageable);
}
