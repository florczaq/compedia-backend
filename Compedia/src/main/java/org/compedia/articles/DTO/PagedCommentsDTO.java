package org.compedia.articles.DTO;

import org.compedia.articles.entities.Comment;

import java.util.List;

/**
 * DTO for paginated comments response.
 *
 * @param comments      List of comments for the current page.
 * @param page          Current page number (0-indexed).
 * @param size          Number of comments per page.
 * @param totalElements Total number of comments across all pages.
 * @param totalPages    Total number of pages available.
 */
public record PagedCommentsDTO(List<Comment> comments, int page, long size, long totalElements, int totalPages) {
}
