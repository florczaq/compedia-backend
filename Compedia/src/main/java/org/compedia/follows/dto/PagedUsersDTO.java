package org.compedia.follows.dto;

import org.compedia.users.entities.User;

import java.util.List;

public record PagedUsersDTO(
  List<User> content,
  int page,
  int size,
  long totalElements,
  int totalPages) {
}
