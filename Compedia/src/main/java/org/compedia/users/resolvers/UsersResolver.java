package org.compedia.users.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.users.dto.UserDTO;
import org.compedia.users.entities.User;
import org.compedia.users.services.UsersService;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class UsersResolver {
    private final UsersService usersService;

    public UserDTO updateUsersName(String name) {
        return usersService.updateUsersName(name).toDTO();
    }

    /* TODO
     * Update email
     * Update password
     * Delete account
     * Get user info
     */
}
