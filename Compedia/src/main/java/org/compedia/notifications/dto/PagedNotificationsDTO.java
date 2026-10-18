package org.compedia.notifications.dto;

import org.compedia.notifications.entities.Notification;

import java.util.List;

public record PagedNotificationsDTO(
  List<Notification> content,
  int page,
  int size,
  long totalElements,
  int totalPages) {
}
