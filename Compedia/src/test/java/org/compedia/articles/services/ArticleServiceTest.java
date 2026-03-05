package org.compedia.articles.services;

import org.compedia.articles.DTO.PagedArticlesDTO;
import org.compedia.articles.DTO.PagedCommentsDTO;
import org.compedia.articles.DTO.RatingDTO;
import org.compedia.articles.entities.Article;
import org.compedia.articles.entities.Comment;
import org.compedia.articles.repositories.*;
import org.compedia.exception.article.IllegalArgumentCustomException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void getRatingForArticleReturnsRatingForExistingArticle () {
        String articleId = "123467";
        when(ratingRepository.countByArticleIdAndPositive(articleId, true)).thenReturn(5);
        when(ratingRepository.countByArticleIdAndPositive(articleId, false)).thenReturn(2);
        
        RatingDTO result = articleService.getRatingForArticle(articleId);
        
        assertEquals(5, result.positive());
        assertEquals(2, result.negative());
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, true);
        verify(ratingRepository, times(1)).countByArticleIdAndPositive(articleId, false);
    }
    
    @DisplayName("Should return comments for existing article id")
    @Test
    void getCommentsForArticleReturnsCommentsForValidId ()
      throws IllegalArgumentCustomException {
        String articleId = "ABC123";
        PagedCommentsDTO comments = new PagedCommentsDTO(List.of(new Comment(), new Comment()), 0, 2, 2, 1);
        when(commentRepository.findCommentsByArticleId(eq(articleId), any(Pageable.class)))
          .thenReturn(new PageImpl<>(comments.comments()));
        
        
        PagedCommentsDTO result = commentService.getCommentsForArticle(articleId, 0, 5, "id", true);
        
        assertEquals(comments, result);
        verify(commentRepository, times(1)).findCommentsByArticleId(eq(articleId), any(Pageable.class));
    }
    
}
