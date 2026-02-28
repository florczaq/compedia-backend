package org.compedia.articles.DTO;

import org.compedia.articles.entities.Comment;

import java.util.List;

public record PagedCommentsDTO(List<Comment> comments, int page, long size, long totalElements, int totalPages) {
}
