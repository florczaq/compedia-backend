package org.compedia.articles.DTO;

import org.compedia.articles.entities.Article;

import java.util.List;

/**
 * DTO for paginated articles response.
 *
 * @param articles      List of articles for the current page.
 * @param page          Current page number (0-indexed).
 * @param size          Number of articles per page.
 * @param totalElements Total number of articles across all pages.
 * @param totalPages    Total number of pages available.
 */
public record PagedArticlesDTO(
  List<Article> articles,
  int page,
  int size,
  long totalElements,
  int totalPages) {
}
