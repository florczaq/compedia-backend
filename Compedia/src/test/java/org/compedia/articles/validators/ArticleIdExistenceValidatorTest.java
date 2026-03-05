package org.compedia.articles.validators;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.general.EntityNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleIdExistenceValidatorTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private ConstraintValidatorContext context;

    private ArticleIdExistenceValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ArticleIdExistenceValidator(articleRepository);
    }

    @DisplayName("isValid returns true when article exists")
    @Test
    void isValid_returnsTrueWhenArticleExists() {
        String existingId = "ABC123";
        when(articleRepository.existsById(existingId)).thenReturn(true);

        boolean result = validator.isValid(existingId, context);

        assertTrue(result);
        verify(articleRepository, times(1)).existsById(existingId);
    }

    @DisplayName("isValid throws EntityNotFoundException when article does not exist")
    @Test
    void isValid_throwsEntityNotFoundWhenArticleDoesNotExist() {
        String missingId = "MISSING";
        when(articleRepository.existsById(missingId)).thenReturn(false);

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> validator.isValid(missingId, context)
        );

        assertEquals("Article with id " + missingId + " does not exist", exception.getMessage());
        verify(articleRepository, times(1)).existsById(missingId);
    }
}

