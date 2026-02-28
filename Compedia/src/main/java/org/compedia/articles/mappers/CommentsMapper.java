package org.compedia.articles.mappers;

import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.entities.Comment;
import org.springframework.data.domain.Page;

public class CommentsMapper {
    public static PagedCommentsDTO toPagedComments (Page<Comment> page) {
        return new PagedCommentsDTO(
          page.getContent(),
          page.getNumber(),
          page.getSize(),
          page.getTotalElements(),
          page.getTotalPages()
        );
    }
}
