package org.compedia.articles.validators;

import jakarta.validation.ConstraintValidatorContext;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.general.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ArticleValidatorTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private ConstraintValidatorContext context;

    @Mock
    private ConstraintValidatorContext.ConstraintViolationBuilder violationBuilder;

    private ArticleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ArticleValidator(articleRepository);
    }

    @DisplayName("isValid returns true when ID is 6 alphanumeric characters and article exists")
    @Test
    void isValid_returnsTrueForValidExistingArticleId() {
        String validId = "ABC123";
        when(articleRepository.existsById(validId)).thenReturn(true);

        boolean result = validator.isValid(validId, context);

        assertTrue(result);
        verify(articleRepository, times(1)).existsById(validId);
        verifyNoInteractions(context);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID is shorter than 6 characters")
    @Test
    void isValid_buildsViolationForIdShorterThanSixCharacters() {
        String shortId = "AB12";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        boolean result = validator.isValid(shortId, context);

        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID is longer than 6 characters")
    @Test
    void isValid_buildsViolationForIdLongerThanSixCharacters() {
        String longId = "ABC1234";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        boolean result = validator.isValid(longId, context);

        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID contains non-alphanumeric characters")
    @Test
    void isValid_buildsViolationForIdWithSpecialCharacters() {
        String specialId = "AB!@#1";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        boolean result = validator.isValid(specialId, context);

        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID contains spaces")
    @Test
    void isValid_buildsViolationForIdWithSpaces() {
        String spacedId = "AB 123";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        boolean result = validator.isValid(spacedId, context);

        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid throws EntityNotFoundException when ID format is valid but article does not exist")
    @Test
    void isValid_throwsEntityNotFoundExceptionWhenArticleDoesNotExist() {
        String missingId = "XYZ999";
        when(articleRepository.existsById(missingId)).thenReturn(false);

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> validator.isValid(missingId, context)
        );

        assertEquals("Article with id [" + missingId + "] does not exist", exception.getMessage());
        verify(articleRepository, times(1)).existsById(missingId);
    }

    @DisplayName("isValid throws NullPointerException for null input")
    @Test
    @SuppressWarnings("ConstantConditions")
    void isValid_throwsNPEForNull() {
        assertThrows(NullPointerException.class, () -> validator.isValid(null, context));
    }

    @DisplayName("isValid does not check repository when ID has invalid format")
    @Test
    void isValid_doesNotCheckRepositoryWhenFormatIsInvalid() {
        String invalidId = "!!!!!";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        validator.isValid(invalidId, context);

        verifyNoInteractions(articleRepository);
    }
}

