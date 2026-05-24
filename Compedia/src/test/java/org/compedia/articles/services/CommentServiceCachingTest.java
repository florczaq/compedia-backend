package org.compedia.articles.services;

import org.compedia.comments.dto.PagedCommentsDTO;
import org.compedia.articles.entities.Article;
import org.compedia.comments.entities.Comment;
import org.compedia.comments.repositories.CommentRatingRepository;
import org.compedia.comments.repositories.CommentRepository;
import org.compedia.comments.services.CommentService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentService - Caching Tests")
class CommentServiceCachingTest {
    
    @Mock
    private CommentRepository commentRepository;
    
    @Mock
    private CommentRatingRepository commentRatingRepository;
    
    @Mock
    private ArticleService articleService;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private CacheManager cacheManager;
    
    @Mock
    private Cache cache;
    
    private CommentService commentService;
    
    private static final String TEST_ARTICLE_ID = "ABC123";
    private static final String TEST_USER_ID = "user-123";
    
    @BeforeEach
    void setUp () {
        commentService = new CommentService(
          commentRepository, commentRatingRepository, articleService, userRepository, cacheManager
        );
    }
    
    @DisplayName("Should evict cache entries for article when comment is added")
    @Test
    void addCommentToArticleEvictsCacheForArticle ()
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = createCacheMapWithEntries();
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null);
        
        // then
        verify(cache, times(3)).evict(anyString());
    }
    
    @DisplayName("Should evict cache entries for article when comment is deleted")
    @Test
    void deleteCommentEvictsCacheForArticle () throws EntityNotFoundException, ForbiddenOperationException {
        // given
        Comment comment = createMockCommentWithArticle();
        LinkedHashMap<Object, Object> cacheMap = createCacheMapWithEntries();
        
        when(commentRepository.findById(1)).thenReturn(Optional.of(comment));
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        doNothing().when(commentRepository).deleteById(1);
        
        // when
        boolean result = commentService.deleteComment(1, TEST_USER_ID);
        
        // then
        assertTrue(result);
        verify(cache, times(3)).evict(anyString());
    }
    
    @DisplayName("Should evict cache entries for article when comment is edited")
    @Test
    void editCommentEvictsCacheForArticle ()
      throws EntityNotFoundException, MissingArgumentException, ForbiddenOperationException {
        // given
        Comment comment = createMockCommentWithArticle();
        LinkedHashMap<Object, Object> cacheMap = createCacheMapWithEntries();
        
        when(commentRepository.findById(1)).thenReturn(Optional.of(comment));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.editComment(1, "Updated content", TEST_USER_ID);
        
        // then
        verify(cache, times(3)).evict(anyString());
    }
    
    @DisplayName("Should only evict cache entries matching the article ID")
    @Test
    void evictCommentCacheOnlyEvictsEntriesForSpecificArticle ()
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = createMixedCacheMap();
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null);
        
        // then
        verify(cache, times(3)).evict(argThat(key ->
          key instanceof String && ((String) key).startsWith(TEST_ARTICLE_ID + "-")
        ));
        verify(cache, never()).evict("XYZ789-0-10-id-true");
        verify(cache, never()).evict("DEF456-1-5-rating-false");
    }
    
    @DisplayName("Should handle cache eviction when cache is empty")
    @Test
    void evictCommentCacheHandlesEmptyCache ()
      throws EntityNotFoundException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        assertDoesNotThrow(() ->
          commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null)
        );
        
        // then
        verify(cache, never()).evict(anyString());
    }
    
    @DisplayName("Should throw exception when comments cache not found in cache manager")
    @Test
    void evictCommentCacheThrowsExceptionWhenCacheNotFound ()
      throws EntityNotFoundException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(null);
        
        // when & then
        assertThrows(
          IllegalStateException.class, () ->
            commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null)
        );
    }
    
    @DisplayName("Should evict multiple cache entries with different pagination parameters")
    @Test
    void evictCommentCacheEvictsAllPaginationVariations ()
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        cacheMap.put(TEST_ARTICLE_ID + "-0-10-id-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-1-10-id-true", new PagedCommentsDTO(List.of(), 1, 10, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-0-20-rating-false", new PagedCommentsDTO(List.of(), 0, 20, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-2-5-datePosted-true", new PagedCommentsDTO(List.of(), 2, 5, 0, 0));
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null);
        
        // then
        verify(cache, times(4)).evict(anyString());
    }
    
    @DisplayName("Should not evict cache when delete comment fails")
    @Test
    void deleteCommentDoesNotEvictCacheWhenDeletionFails () throws EntityNotFoundException, ForbiddenOperationException {
        // given
        Comment comment = createMockCommentWithArticle();
        
        when(commentRepository.findById(1)).thenReturn(Optional.of(comment));
        doThrow(new RuntimeException("Database error")).when(commentRepository).deleteById(1);
        
        // when
        boolean result = commentService.deleteComment(1, TEST_USER_ID);
        
        // then
        assertFalse(result);
        verify(cacheManager, never()).getCache(anyString());
    }
    
    @DisplayName("Should evict cache entries with null or empty sort parameters")
    @Test
    void evictCommentCacheHandlesNullSortParameters ()
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        cacheMap.put(TEST_ARTICLE_ID + "-0-10-null-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-0-10--false", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null);
        
        // then
        verify(cache, times(2)).evict(anyString());
    }
    
    @DisplayName("Should preserve cache entries for different content when one is modified")
    @Test
    void cacheEvictionDoesNotAffectOtherArticles ()
      throws EntityNotFoundException, MissingArgumentException, IllegalArgumentCustomException {
        // given
        Article article = createMockArticle();
        User user = createMockUser();
        Comment comment = createMockComment();
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        cacheMap.put(TEST_ARTICLE_ID + "-0-10-id-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put("OTHER123-0-10-id-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put("DIFF456-1-5-rating-false", new PagedCommentsDTO(List.of(), 1, 5, 0, 0));
        
        when(articleService.getArticleById(TEST_ARTICLE_ID)).thenReturn(article);
        when(userRepository.findById(TEST_USER_ID)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenReturn(comment);
        when(cacheManager.getCache("comments")).thenReturn(cache);
        when(cache.getNativeCache()).thenReturn(cacheMap);
        
        // when
        commentService.addCommentToArticle(TEST_ARTICLE_ID, "Test content", TEST_USER_ID, null);
        
        // then
        verify(cache, times(1)).evict(TEST_ARTICLE_ID + "-0-10-id-true");
        verify(cache, never()).evict("OTHER123-0-10-id-true");
        verify(cache, never()).evict("DIFF456-1-5-rating-false");
    }
    
    private Article createMockArticle () {
        Article article = new Article();
        article.setId(TEST_ARTICLE_ID);
        article.setTitle("Test Article");
        article.setContent("Test Content");
        return article;
    }
    
    private User createMockUser () {
        return new User(TEST_USER_ID, "Test User", "test@test.com", "pass", null);
    }
    
    private Comment createMockComment () {
        Comment comment = new Comment();
        comment.setId(1);
        comment.setContent("Test comment");
        comment.setDatePosted(LocalDateTime.now());
        return comment;
    }
    
    private Comment createMockCommentWithArticle () {
        Comment comment = createMockComment();
        Article article = createMockArticle();
        comment.setUser(createMockUser());
        comment.setArticle(article);
        return comment;
    }
    
    private LinkedHashMap<Object, Object> createCacheMapWithEntries () {
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        cacheMap.put(
          CommentServiceCachingTest.TEST_ARTICLE_ID + "-0-10-id-true",
          new PagedCommentsDTO(List.of(), 0, 10, 0, 0)
        );
        cacheMap.put(
          CommentServiceCachingTest.TEST_ARTICLE_ID + "-1-10-id-true",
          new PagedCommentsDTO(List.of(), 1, 10, 0, 0)
        );
        cacheMap.put(
          CommentServiceCachingTest.TEST_ARTICLE_ID + "-0-20-rating-false",
          new PagedCommentsDTO(List.of(), 0, 20, 0, 0)
        );
        return cacheMap;
    }
    
    private LinkedHashMap<Object, Object> createMixedCacheMap () {
        LinkedHashMap<Object, Object> cacheMap = new LinkedHashMap<>();
        cacheMap.put(TEST_ARTICLE_ID + "-0-10-id-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-1-10-id-true", new PagedCommentsDTO(List.of(), 1, 10, 0, 0));
        cacheMap.put(TEST_ARTICLE_ID + "-0-20-rating-false", new PagedCommentsDTO(List.of(), 0, 20, 0, 0));
        cacheMap.put("XYZ789-0-10-id-true", new PagedCommentsDTO(List.of(), 0, 10, 0, 0));
        cacheMap.put("DEF456-1-5-rating-false", new PagedCommentsDTO(List.of(), 1, 5, 0, 0));
        return cacheMap;
    }
}
