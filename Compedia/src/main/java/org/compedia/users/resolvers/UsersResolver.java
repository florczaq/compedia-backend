package org.compedia.users.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.common.exceptions.custom.IllegalArgumentCustomException;
import org.compedia.common.exceptions.custom.UnsuccessfulOperationException;
import org.compedia.users.dto.UserActionRequestDTO;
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

    @MutationMapping
    public UserDTO changeUsersPassword(@Argument String password, @Argument String actionId) throws IllegalArgumentCustomException {
        return usersService.changeUsersPassword(password, actionId).toDTO();
    }

    @MutationMapping
    public UserDTO changeUsersEmail(@Argument String email, @Argument String actionId) throws IllegalArgumentCustomException {
        return usersService.changeUsersEmail(email, actionId).toDTO();
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public boolean requestUsersEmailChange(@Argument String email, Authentication authentication) throws UnsuccessfulOperationException {
        usersService.requestUsersEmailChange(email, authentication);
        return true;
    }

    @QueryMapping
    public boolean requestUsersPasswordChange(String email) throws UnsuccessfulOperationException {
        usersService.requestUsersPasswordChange(email);
        return true;
    }


    @QueryMapping
    public UserActionRequestDTO getActionDetails(@Argument String actionId) {
        return usersService.getActionDetails(actionId).toDTO();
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