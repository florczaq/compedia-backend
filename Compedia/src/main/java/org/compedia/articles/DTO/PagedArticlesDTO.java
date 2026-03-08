package org.compedia.articles.DTO;

import org.compedia.articles.entities.Article;

import java.util.List;

/**
 * DTO for paginated content response.
 *
 * @param content      List of content for the current page.
 * @param page          Current page number (0-indexed).
 * @param size          Number of content per page.
 * @param totalElements Total number of content across all pages.
 * @param totalPages    Total number of pages available.
 */
public record PagedArticlesDTO(
  List<Article> content,
  int page,
  int size,
  long totalElements,
  int totalPages) {
}
