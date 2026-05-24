package org.compedia.users.services;

import lombok.RequiredArgsConstructor;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsersService {
    private final UserRepository userRepository;

    public User updateUsersName(String name) {
        throw new UnsupportedOperationException("Not implemented yet");
    }


}
