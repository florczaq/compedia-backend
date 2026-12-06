package org.compedia.users.dto;

import java.time.LocalDateTime;

public record UserDTO(String id, String name, String email, String role, LocalDateTime dateCreated, boolean termsAccepted,
                      boolean emailVerified) {

}
