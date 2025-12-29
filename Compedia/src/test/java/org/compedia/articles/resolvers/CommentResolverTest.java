package org.compedia.articles.resolvers;

import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.services.CommentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CommentResolverTest {
    @Mock
    private CommentService service;

    @InjectMocks
    private CommentResolver resolver;

    public CommentResolverTest() {
        MockitoAnnotations.openMocks(this);
    }

    @DisplayName("Should return list of comments from service")
    @Test
    void commentsDelegatesToService() throws Exception {
        List<Comment> comments = List.of(new Comment(), new Comment());
        when(service.getCommentsForArticle("ABC123")).thenReturn(comments);

        List<Comment> result = resolver.comments("ABC123");

        assertEquals(comments, result);
        verify(service, times(1)).getCommentsForArticle("ABC123");
    }

    @DisplayName("Should return rating DTO for a comment")
    @Test
    void getRatingReturnsRatingDTO() {
        Comment comment = new Comment();
        comment.setId(42);

        RatingDTO rating = new RatingDTO(2, 0);
        when(service.getCommentRating(comment.getId())).thenReturn(rating);

        RatingDTO result = resolver.getRating(comment);

        assertEquals(2, result.positive());
        assertEquals(0, result.negative());
        verify(service, times(1)).getCommentRating(comment.getId());
    }
}

