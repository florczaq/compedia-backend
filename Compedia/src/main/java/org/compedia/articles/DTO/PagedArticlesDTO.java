package org.compedia.articles.DTO;

import org.compedia.articles.entities.Article;

import java.util.List;

public record PagedArticlesDTO(
  List<Article> articles,
  int page,
  int size,
  long totalElements,
  int totalPages) {
}
