package org.compedia.articles.services;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.*;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {
    
    @Mock
    private SubjectRepository subjectRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private ArticleRepository articleRepository;
    
    @Mock
    private ArticleRatingRepository ratingRepository;
    
    @Mock
    private CommentRepository commentRepository;
    
    @Mock
    private CommentRatingRepository commentRatingRepository;
    
    @Mock
    private CacheManager cacheManager;
    
    private ArticleService articleService;
    
    private CommentService commentService;
    
    @BeforeEach
    void setUp () {
        this.articleService = spy(
          new ArticleService(
            this.articleRepository, this.ratingRepository, this.userRepository,
            this.subjectRepository
          ));
        this.commentService = new CommentService(
          this.commentRepository, this.commentRatingRepository, this.articleService, this.userRepository,
          cacheManager
        );
    }
    
    @DisplayName("Should return all articles when repository provides them")
    @Test
    void getAllArticlesReturnsAllArticles () throws IllegalArgumentCustomException {
        List<Article> mockArticles = List.of(new Article(), new Article());
        PagedArticlesDTO mockArticlesDTO = new PagedArticlesDTO(mockArticles, 0, 10, 2, 1);
        when(articleRepository.findAllArticles(any(Pageable.class))).thenReturn(
          new PageImpl<>(mockArticles, PageRequest.of(0, 10), 2));
        
        PagedArticlesDTO result = articleService.getAllArticles(0, 10, "id", true);
        
        assertEquals(mockArticlesDTO, result);
        verify(articleRepository, times(1)).findAllArticles(any(Pageable.class));
    }
    
    @DisplayName("Should return article rating when article exists")
    @Test
    void getRatingForArticleReturnsRatingForExistingArticle ()
      throws WrongArticleIdFormat, EntityNotFoundException {
        String articleId = "123467";
        when(articleRepository.existsArticleById(articleId)).thenReturn(true);
        when(ratingRepository.countByArticleIdAndPositive(articleId, true)).thenReturn(5);
        when(ratingRepository.countByArticleIdAndPositive(articleId, false)).thenReturn(2);
        
        RatingDTO result = articleService.getRatingForArticle(articleId);
        
        assertEquals(5, result.positive());
        assertEquals(2, result.negative());
        verify(articleRepository, times(1)).existsArticleById(articleId);
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, true);
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, false);
    }
    
    @DisplayName("validateArticleId accepts a valid ID")
    @Test
    void validateArticleId_acceptsValidId () {
        assertDoesNotThrow(() -> articleService.validateArticleId("ABC123"));
        assertDoesNotThrow(() -> articleService.validateArticleId("abc123"));
    }
    
    @DisplayName("validateArticleId throws WrongArticleIdFormat for malformed ID")
    @Test
    void validateArticleId_throwsForInvalidId () {
        WrongArticleIdFormat exceptionShort = assertThrows(
          WrongArticleIdFormat.class, () -> articleService.validateArticleId("abc12"));
        assertEquals(
          "Wrong article ID format. Expected format: 6 alphanumeric characters (A-Z, a-z, 0-9).",
          exceptionShort.getMessage()
        );
        
        WrongArticleIdFormat exceptionSpecial = assertThrows(
          WrongArticleIdFormat.class, () -> articleService.validateArticleId("ab$123"));
        assertEquals(
          "Wrong article ID format. Expected format: 6 alphanumeric characters (A-Z, a-z, 0-9).",
          exceptionSpecial.getMessage()
        );
    }
    
    @DisplayName("Should throw WrongArticleIdFormat when article ID format is invalid")
    @Test
    void getRatingForArticleThrowsExceptionForInvalidArticleIdFormat () {
        String invalidArticleId = "abc-123";
        
        WrongArticleIdFormat exception = assertThrows(
          WrongArticleIdFormat.class, () -> articleService.getRatingForArticle(invalidArticleId));
        
        assertEquals(
          "Wrong article ID format. Expected format: 6 alphanumeric characters (A-Z, a-z, 0-9).",
          exception.getMessage()
        );
        verifyNoInteractions(articleRepository);
        verifyNoInteractions(ratingRepository);
    }
    
    @DisplayName("Should throw EntityNotFoundException when article does not exist")
    @Test
    void getRatingForArticleThrowsExceptionForNonExistingArticle () {
        String articleId = "123456";
        when(articleRepository.existsArticleById(articleId)).thenReturn(false);
        
        EntityNotFoundException exception = assertThrows(
          EntityNotFoundException.class, () -> articleService.getRatingForArticle(articleId));
        
        assertEquals("Article with id: [123456] does not exist.", exception.getMessage());
        verify(articleRepository, times(1)).existsArticleById(articleId);
        verifyNoInteractions(ratingRepository);
    }
    
    @DisplayName("Should return comments for existing article id")
    @Test
    void getCommentsForArticleReturnsCommentsForValidId ()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException, IllegalArgumentCustomException {
        String articleId = "ABC123";
        PagedCommentsDTO comments = new PagedCommentsDTO(List.of(new Comment(), new Comment()), 0, 2, 2, 1);
        when(commentRepository.findCommentsByArticleId(eq(articleId), any(Pageable.class)))
          .thenReturn(new PageImpl<>(comments.comments()));
        
        when(articleRepository.existsArticleById(articleId)).thenReturn(true);
        
        PagedCommentsDTO result = commentService.getCommentsForArticle(articleId, 0, 5, "id", true);
        
        assertEquals(comments, result);
        verify(commentRepository, times(1)).findCommentsByArticleId(eq(articleId), any(Pageable.class));
    }
    
    @DisplayName("Should throw WrongArticleIdFormat when article id format is invalid")
    @Test
    void getCommentsForArticleThrowsWrongArticleIdFormatForInvalidId () {
        String invalidId = "abc-123";
        
        assertThrows(
          WrongArticleIdFormat.class, () -> commentService.getCommentsForArticle(invalidId, 0, 1, "id", true));
        verifyNoInteractions(commentRepository);
    }
    
    @DisplayName("Should throw MissingArgumentException when article id is empty")
    @Test
    void getCommentsForArticleThrowsNPEWhenIdIsNull () {
        assertThrows(
          MissingArgumentException.class, () -> commentService.getCommentsForArticle(null, 0, 1, "id", true));
        assertThrows(
          MissingArgumentException.class, () -> commentService.getCommentsForArticle("", 0, 1, "id", true));
        verifyNoInteractions(articleService, commentRepository);
    }
}
