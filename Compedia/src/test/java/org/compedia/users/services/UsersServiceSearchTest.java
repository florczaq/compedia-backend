package org.compedia.users.services;

import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.users.entities.Role;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserActionRequestRepository;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsersServiceSearchTest {
    @Mock
    private UserRepository userRepository;

    private UsersService service;

    @BeforeEach
    void setUp() {
        service = new UsersService(
            userRepository, mock(UserActionRequestRepository.class),
            mock(org.compedia.email.services.EmailService.class), mock(PasswordEncoder.class));
    }

    @DisplayName("Should search names case-insensitively with the role filter and escape LIKE wildcards")
    @Test
    void searchesWithRoleFilter() throws Exception {
        Page<User> found = new PageImpl<>(List.of(new User().setId("u1").setRole(Role.PROFESSOR)));
        when(userRepository.searchByName(eq("%100\\%\\_ann%"), eq(Role.PROFESSOR), any(Pageable.class))).thenReturn(found);

        var result = service.searchUsers(" 100%_ANN ", "professor", 0, 20);

        assertEquals(1, result.content().size());
        assertEquals(1, result.totalElements());
    }

    @DisplayName("Should match everyone, in any role, when search and role are blank, and cap the page size")
    @Test
    void blankSearchMatchesAll() throws Exception {
        when(userRepository.searchByName(eq("%%"), eq(null), any(Pageable.class))).thenReturn(Page.empty());

        service.searchUsers(null, " ", -3, 5000);

        var pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(userRepository).searchByName(eq("%%"), eq(null), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(100, pageable.getValue().getPageSize());
    }

    @DisplayName("Should reject an unknown role")
    @Test
    void rejectsUnknownRole() {
        assertThrows(IllegalArgumentCustomException.class, () -> service.searchUsers("a", "WIZARD", 0, 20));
    }
}
