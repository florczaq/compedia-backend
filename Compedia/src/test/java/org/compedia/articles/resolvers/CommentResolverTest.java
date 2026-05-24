package org.compedia.articles.resolvers;

import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.common.dto.RatingDTO;
import org.compedia.comments.entities.Comment;
import org.compedia.comments.services.CommentService;
import org.compedia.comments.resolvers.CommentResolver;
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
    
    public CommentResolverTest () {
        MockitoAnnotations.openMocks(this);
    }
    
    @DisplayName("Should return list of comments from service")
    @Test
    void commentsDelegatesToService () throws Exception {
        //given
        PagedCommentsDTO comments = new PagedCommentsDTO(List.of(new Comment(), new Comment()), 0, 0, 0, 0);
        when(service.getCommentsForArticle("ABC123", 0, 0, "", true)).thenReturn(comments);
        
        //when
        PagedCommentsDTO result = resolver.comments("ABC123", 0, 0, "", true);
        
        //then
        assertEquals(comments, result);
        verify(service, times(1)).getCommentsForArticle("ABC123", 0, 0, "", true);
    }
    
    @DisplayName("Should return rating DTO for a comment")
    @Test
    void getRatingReturnsRatingDTO () {
        //given
        Comment comment = new Comment();
        comment.setId(42);
        
        RatingDTO rating = new RatingDTO(2, 0);
        when(service.getCommentRating(comment.getId())).thenReturn(rating);
        
        //when
        RatingDTO result = resolver.getRating(comment);
        
        //then
        assertEquals(2, result.positive());
        assertEquals(0, result.negative());
        verify(service, times(1)).getCommentRating(comment.getId());
    }
}

