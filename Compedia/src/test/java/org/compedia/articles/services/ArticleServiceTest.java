package org.compedia.articles.services;

import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.*;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.article.WrongArticleIdFormat;
import org.compedia.exception.general.EntityNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.compedia.security.authentication.repositories.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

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
    
    @InjectMocks
    private final ArticleService articleService;
    
    @InjectMocks
    private final CommentService commentService;
    
    public ArticleServiceTest () {
        MockitoAnnotations.openMocks(this);
        // Manually construct services with mocked repositories to ensure dependencies are non-null
        this.articleService = spy(
          new ArticleService(
            this.articleRepository, this.ratingRepository, this.userRepository,
            this.subjectRepository
          ));
        this.commentService = new CommentService(
          this.commentRepository, this.commentRatingRepository, this.articleService, this.userRepository);
    }
    
    @DisplayName("Should return all articles when repository provides them")
    @Test
    void getAllArticlesReturnsAllArticles () {
        List<Article> mockArticles = List.of(new Article(), new Article());
        when(articleRepository.findAll()).thenReturn(mockArticles);
        
        List<Article> result = articleService.getAllArticles();
        
        assertEquals(mockArticles, result);
        verify(articleRepository, times(1)).findAll();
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
    
    @DisplayName("Should throw ArticleNotFoundException when article does not exist")
    @Test
    void getRatingForArticleThrowsExceptionForNonExistingArticle () {
        String articleId = "123456";
        when(articleRepository.existsArticleById(articleId)).thenReturn(false);
        
        ArticleNotFoundException exception = assertThrows(
          ArticleNotFoundException.class, () -> articleService.getRatingForArticle(articleId));
        
        assertEquals("Article with id: [123456] does not exists.", exception.getMessage());
        verify(articleRepository, times(1)).existsArticleById(articleId);
        verifyNoInteractions(ratingRepository);
    }
    
    @DisplayName("Should return comments for existing article id")
    @Test
    void getCommentsForArticleReturnsCommentsForValidId ()
      throws WrongArticleIdFormat, MissingArgumentException, EntityNotFoundException {
        String articleId = "ABC123";
        List<Comment> comments = List.of();
        when(commentRepository.findByArticleId(articleId)).thenReturn(comments);
        when(articleRepository.existsArticleById(articleId)).thenReturn(true);
        
        List<Comment> result = commentService.getCommentsForArticle(articleId);
        
        assertEquals(comments, result);
        verify(articleService, times(1)).validateArticleId(articleId);
        verify(commentRepository, times(1)).findByArticleId(articleId);
    }
    
    @DisplayName("Should throw WrongArticleIdFormat when article id format is invalid")
    @Test
    void getCommentsForArticleThrowsWrongArticleIdFormatForInvalidId () throws WrongArticleIdFormat {
        String invalidId = "abc-123";
        
        assertThrows(WrongArticleIdFormat.class, () -> commentService.getCommentsForArticle(invalidId));
        verify(articleService, times(1)).validateArticleId(invalidId);
        verifyNoInteractions(commentRepository);
    }
    
    @DisplayName("Should throw MissingArgumentException when article id is empty")
    @Test
    void getCommentsForArticleThrowsNPEWhenIdIsNull () {
        assertThrows(MissingArgumentException.class, () -> commentService.getCommentsForArticle(null));
        assertThrows(MissingArgumentException.class, () -> commentService.getCommentsForArticle(""));
        verifyNoInteractions(articleService, commentRepository);
    }
}
