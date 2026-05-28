package org.compedia.users.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.custom.UnsuccessfulOperationException;
import org.compedia.users.dto.UserDTO;
import org.compedia.users.services.UsersService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class UsersResolver {
    private final UsersService usersService;

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public UserDTO changeUsersName(@Argument String name, Authentication authentication) {
        return usersService.changeUsersName(name, authentication).toDTO();
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public boolean requestUsersEmailChange(Authentication authentication) throws UnsuccessfulOperationException {
        usersService.requestUsersEmailChange(authentication);
        return true;
    }

    @QueryMapping
    public boolean requestUsersPasswordChange(String email) throws UnsuccessfulOperationException {
        usersService.requestUsersPasswordChange(email);
        return true;
    }


    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public UserDTO getCurrentUser(Authentication authentication) {
        return usersService.getUser(authentication).toDTO();
    }

    @QueryMapping
    public UserDTO getUserById(@Argument String id) {
        return usersService.getUser(id).toDTO();
    }

}