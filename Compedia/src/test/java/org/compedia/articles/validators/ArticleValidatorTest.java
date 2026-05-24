package org.compedia.articles.validators;

import jakarta.validation.ConstraintValidatorContext;
import org.compedia.common.annotations.validators.ArticleValidator;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleValidatorTest {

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
        //given
        String validId = "ABC123";
        when(articleRepository.existsById(validId)).thenReturn(true);

        //when
        boolean result = validator.isValid(validId, context);

        //then
        assertTrue(result);
        verify(articleRepository, times(1)).existsById(validId);
        verifyNoInteractions(context);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID is shorter than 6 characters")
    @Test
    void isValid_buildsViolationForIdShorterThanSixCharacters() {
        //given
        String shortId = "AB12";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        //when
        boolean result = validator.isValid(shortId, context);

        //then
        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID is longer than 6 characters")
    @Test
    void isValid_buildsViolationForIdLongerThanSixCharacters() {
        //given
        String longId = "ABC1234";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        //when
        boolean result = validator.isValid(longId, context);

        //then
        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID contains non-alphanumeric characters")
    @Test
    void isValid_buildsViolationForIdWithSpecialCharacters() {
        //given
        String specialId = "AB!@#1";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        //when
        boolean result = validator.isValid(specialId, context);

        //then
        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid builds constraint violation and returns false when ID contains spaces")
    @Test
    void isValid_buildsViolationForIdWithSpaces() {
        //given
        String spacedId = "AB 123";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        //when
        boolean result = validator.isValid(spacedId, context);

        //then
        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Article ID must be exactly 6 alphanumeric characters.");
        verifyNoInteractions(articleRepository);
    }

    @DisplayName("isValid throws EntityNotFoundException when ID format is valid but article does not exist")
    @Test
    void isValid_throwsEntityNotFoundExceptionWhenArticleDoesNotExist() {
        //given
        String missingId = "XYZ999";
        when(articleRepository.existsById(missingId)).thenReturn(false);

        //when
        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> validator.isValid(missingId, context)
        );

        //then
        assertEquals("Article with id [" + missingId + "] does not exist", exception.getMessage());
        verify(articleRepository, times(1)).existsById(missingId);
    }

    @DisplayName("isValid throws NullPointerException for null input")
    @Test
    @SuppressWarnings("ConstantConditions")
    void isValid_throwsNPEForNull() {
        //given
        //no specific setup required

        //when
        //then
        assertThrows(NullPointerException.class, () -> validator.isValid(null, context));
    }

    @DisplayName("isValid does not check repository when ID has invalid format")
    @Test
    void isValid_doesNotCheckRepositoryWhenFormatIsInvalid() {
        //given
        String invalidId = "!!!!!";
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);

        //when
        validator.isValid(invalidId, context);

        //then
        verifyNoInteractions(articleRepository);
    }
}
