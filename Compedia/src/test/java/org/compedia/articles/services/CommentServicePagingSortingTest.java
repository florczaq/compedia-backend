package org.compedia.articles.services;

import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.CommentRatingRepository;
import org.compedia.articles.repositories.CommentRepository;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentService - Paging and Sorting Tests")
class CommentServicePagingSortingTest {
    
    @Mock
    private CommentRepository commentRepository;
    
    @Mock
    private CommentRatingRepository commentRatingRepository;
    
    @Mock
    private ArticleService articleService;
    
    @Mock
    private UserRepository userRepository;
    
    private CommentService commentService;
    
    private static final String TEST_ARTICLE_ID = "article-123";
    
    @BeforeEach
    void setUp() {
        commentService = new CommentService(
            commentRepository, commentRatingRepository, articleService, userRepository
        );
    }
    
    @DisplayName("Should return first page of comments with correct page number")
    @Test
    void testGetCommentsForArticle_ReturnsFirstPage()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(5);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 45);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        assertEquals(45, result.totalElements());
        assertEquals(5, result.totalPages());
        assertEquals(5, result.comments().size());
    }

    @DisplayName("Should return second page of comments with correct page number")
    @Test
    void testGetCommentsForArticle_ReturnsSecondPage()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> secondPageComments = createMockComments(10, 10);
        Page<Comment> mockPage = new PageImpl<>(secondPageComments, PageRequest.of(1, 10), 25);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 1, 10, "datePosted", true
        );
        
        // then
        assertEquals(1, result.page());
        assertEquals(10, result.size());
        assertEquals(25, result.totalElements());
        assertEquals(3, result.totalPages());
        assertEquals(10, result.comments().size());
    }
    
    @DisplayName("Should return last page with fewer items than page size")
    @Test
    void testGetCommentsForArticle_ReturnsLastPageWithFewerItems()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> lastPageComments = createMockComments(5, 20);
        Page<Comment> mockPage = new PageImpl<>(lastPageComments, PageRequest.of(2, 10), 25);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 2, 10, "datePosted", true
        );
        
        // then
        assertEquals(2, result.page());
        assertEquals(5, result.comments().size());
        assertEquals(25, result.totalElements());
        assertEquals(3, result.totalPages());
    }
    
    @DisplayName("Should return empty page when no comments exist")
    @Test
    void testGetCommentsForArticle_ReturnsEmptyPage()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        Page<Comment> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(emptyPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        assertEquals(0, result.comments().size());
        assertEquals(0, result.totalElements());
        assertEquals(0, result.totalPages());
    }
    
    @DisplayName("Should handle different page sizes correctly")
    @ParameterizedTest
    @ValueSource(ints = {5, 10, 20, 50})
    void testGetCommentsForArticle_HandlesDifferentPageSizes(int pageSize)
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(pageSize);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, pageSize), 100);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, pageSize, "datePosted", true
        );
        
        // then
        assertEquals(pageSize, result.size());
        assertEquals(pageSize, result.comments().size());
    }
    
    
    @DisplayName("Should sort comments by datePosted in ascending order")
    @Test
    void testGetCommentsForArticle_SortByDatePostedAscending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        verify(commentRepository).findCommentsByArticleId(eq(TEST_ARTICLE_ID), pageableCaptor.capture());
        Pageable capturedPageable = pageableCaptor.getValue();
        
        assertTrue(capturedPageable.getSort().isSorted());
        assertNotNull(capturedPageable.getSort().getOrderFor("datePosted"));
        assertEquals(Sort.Direction.ASC, Objects
          .requireNonNull(capturedPageable.getSort().getOrderFor("datePosted"))
          .getDirection());
    }
    
    @DisplayName("Should sort comments by datePosted in descending order")
    @Test
    void testGetCommentsForArticle_SortByDatePostedDescending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", false
        );
        
        // then
        verify(commentRepository).findCommentsByArticleId(eq(TEST_ARTICLE_ID), pageableCaptor.capture());
        Pageable capturedPageable = pageableCaptor.getValue();
        
        assertTrue(capturedPageable.getSort().isSorted());
        assertNotNull(capturedPageable.getSort().getOrderFor("datePosted"));
        assertEquals(Sort.Direction.DESC, Objects
          .requireNonNull(capturedPageable.getSort().getOrderFor("datePosted"))
          .getDirection());
    }
    
    @DisplayName("Should sort comments by rating in ascending order")
    @Test
    void testGetCommentsForArticle_SortByRatingAscending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleIdOrderByRatingAsc(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "rating", true
        );
        
        // then
        assertEquals(3, result.comments().size());
        verify(commentRepository).findCommentsByArticleIdOrderByRatingAsc(
                eq(TEST_ARTICLE_ID), any(Pageable.class)
        );
        verify(commentRepository, never()).findCommentsByArticleId(
                eq(TEST_ARTICLE_ID), any(Pageable.class)
        );
    }
    
    @DisplayName("Should sort comments by rating in descending order")
    @Test
    void testGetCommentsForArticle_SortByRatingDescending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleIdOrderByRatingDesc(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "rating", false
        );
        
        // then
        assertEquals(3, result.comments().size());
        verify(commentRepository).findCommentsByArticleIdOrderByRatingDesc(
                eq(TEST_ARTICLE_ID), any(Pageable.class)
        );
        verify(commentRepository, never()).findCommentsByArticleId(
                eq(TEST_ARTICLE_ID), any(Pageable.class)
        );
    }

    
    @DisplayName("Should sort comments by custom field in ascending order")
    @Test
    void testGetCommentsForArticle_SortByCustomFieldAscending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "content", true
        );
        
        // then
        verify(commentRepository).findCommentsByArticleId(eq(TEST_ARTICLE_ID), pageableCaptor.capture());
        Pageable capturedPageable = pageableCaptor.getValue();
        
        assertNotNull(capturedPageable.getSort().getOrderFor("content"));
        assertEquals(Sort.Direction.ASC, Objects
          .requireNonNull(capturedPageable.getSort().getOrderFor("content"))
          .getDirection());
    }
    
    @DisplayName("Should sort comments by custom field in descending order")
    @Test
    void testGetCommentsForArticle_SortByCustomFieldDescending()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "id", false
        );
        
        // then
        verify(commentRepository).findCommentsByArticleId(eq(TEST_ARTICLE_ID), pageableCaptor.capture());
        Pageable capturedPageable = pageableCaptor.getValue();
        
        assertNotNull(capturedPageable.getSort().getOrderFor("id"));
        assertEquals(Sort.Direction.DESC, Objects.requireNonNull(capturedPageable.getSort().getOrderFor("id")).getDirection());
    }
    
    @DisplayName("Should handle case-insensitive 'rating' sort parameter")
    @Test
    void testGetCommentsForArticle_HandlesCaseInsensitiveRatingSort()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(3);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), 3);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleIdOrderByRatingDesc(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "RATING", false
        );
        
        // then
        assertEquals(3, result.comments().size());
        verify(commentRepository).findCommentsByArticleIdOrderByRatingDesc(eq(TEST_ARTICLE_ID), any(Pageable.class));
    }
    

    @DisplayName("Should apply both pagination and sorting by rating")
    @Test
    void testGetCommentsForArticle_CombinesPaginationAndRatingSorting()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        int pageNum = 2;
        int pageSize = 15;
        List<Comment> comments = createMockComments(10);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(pageNum, pageSize), 100);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleIdOrderByRatingAsc(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, pageNum, pageSize, "rating", true
        );
        
        // then
        assertEquals(2, result.page());
        assertEquals(15, result.size());
        assertEquals(10, result.comments().size());
        verify(commentRepository).findCommentsByArticleIdOrderByRatingAsc(
                eq(TEST_ARTICLE_ID), pageableCaptor.capture()
        );
        
        Pageable capturedPageable = pageableCaptor.getValue();
        assertEquals(pageNum, capturedPageable.getPageNumber());
        assertEquals(pageSize, capturedPageable.getPageSize());
    }
    
    @DisplayName("Should apply both pagination and sorting by date posted")
    @Test
    void testGetCommentsForArticle_CombinesPaginationAndDateSorting()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        int pageNum = 1;
        int pageSize = 20;
        List<Comment> comments = createMockComments(15);
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(pageNum, pageSize), 75);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, pageNum, pageSize, "datePosted", false
        );
        
        // then
        assertEquals(1, result.page());
        assertEquals(20, result.size());
        assertEquals(15, result.comments().size());
        verify(commentRepository).findCommentsByArticleId(
                eq(TEST_ARTICLE_ID), pageableCaptor.capture()
        );
        
        Pageable capturedPageable = pageableCaptor.getValue();
        assertEquals(pageNum, capturedPageable.getPageNumber());
        assertEquals(pageSize, capturedPageable.getPageSize());
        assertNotNull(capturedPageable.getSort().getOrderFor("datePosted"));
        assertEquals(Sort.Direction.DESC, Objects
          .requireNonNull(capturedPageable.getSort().getOrderFor("datePosted"))
          .getDirection());
    }
    
    @DisplayName("Should correctly calculate total pages from total elements and page size")
    @Test
    void testGetCommentsForArticle_CalculatesTotalPages()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> comments = createMockComments(5);
        long totalElements = 48; // Should result in 5 total pages with size 10
        Page<Comment> mockPage = new PageImpl<>(comments, PageRequest.of(0, 10), totalElements);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        assertEquals(5, result.totalPages());
        assertEquals(48, result.totalElements());
    }
    
    @DisplayName("Should handle very large page numbers gracefully")
    @Test
    void testGetCommentsForArticle_HandlesLargePageNumbers()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        Page<Comment> emptyPage = new PageImpl<>(List.of(), PageRequest.of(9999, 10), 100);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(emptyPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 9999, 10, "datePosted", true
        );
        
        // then
        assertEquals(9999, result.page());
        assertEquals(0, result.comments().size());
    }
    
    @DisplayName("Should handle single comment correctly")
    @Test
    void testGetCommentsForArticle_HandlesSingleComment()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> singleComment = createMockComments(1);
        Page<Comment> mockPage = new PageImpl<>(singleComment, PageRequest.of(0, 10), 1);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        assertEquals(1, result.comments().size());
        assertEquals(1, result.totalElements());
        assertEquals(1, result.totalPages());
    }
    
    @DisplayName("Should maintain comment order in result")
    @Test
    void testGetCommentsForArticle_MaintainsCommentOrder()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        // given
        List<Comment> orderedComments = createMockComments(5);
        Page<Comment> mockPage = new PageImpl<>(orderedComments, PageRequest.of(0, 10), 5);
        
        doNothing().when(articleService).validateArticleId(TEST_ARTICLE_ID);
        doNothing().when(articleService).validateArticlePresence(TEST_ARTICLE_ID);
        when(commentRepository.findCommentsByArticleId(eq(TEST_ARTICLE_ID), any(Pageable.class)))
                .thenReturn(mockPage);
        
        // when
        PagedCommentsDTO result = commentService.getCommentsForArticle(
                TEST_ARTICLE_ID, 0, 10, "datePosted", true
        );
        
        // then
        for (int i = 0; i < result.comments().size(); i++) {
            assertEquals(i, result.comments().get(i).getId());
        }
    }
    
    private List<Comment> createMockComments(int count) {
        return createMockComments(count, 0);
    }
    
    private List<Comment> createMockComments(int count, int startId) {
        return IntStream.range(startId, startId + count)
                .mapToObj(i -> {
                    Comment comment = new Comment();
                    comment.setId(i);
                    comment.setContent("Test comment " + i);
                    comment.setDatePosted(LocalDateTime.now().minusHours(count - i));
                    return comment;
                })
                .toList();
    }
}