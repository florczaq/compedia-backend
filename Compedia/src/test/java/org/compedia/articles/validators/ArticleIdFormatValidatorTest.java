package org.compedia.articles.validators;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.compedia.articles.annotations.ValidArticleIdFormat;

import java.lang.annotation.Annotation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ArticleIdFormatValidatorTest {

    @DisplayName("isValid returns true for string matching the pattern")
    @Test
    void isValid_acceptsAlphanumericString() {
        //given
        ArticleIdFormatValidator validator = new ArticleIdFormatValidator();
        ValidArticleIdFormat annotation = new ValidArticleIdFormat() {
            @Override public String pattern() { return "^[a-zA-Z0-9]+$"; }
            @Override public String message() { return "Article ID must be alphanumeric"; }
            
            @Override
            public Class<?>[] groups () {
                return new Class[0];
            }
            
            @Override
            public Class<? extends Payload>[] payload () {
                return new Class[0];
            }
            
            @Override public Class<? extends Annotation> annotationType() { return ValidArticleIdFormat.class; }
        };
        validator.initialize(annotation);
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class);

        //when
        boolean result = validator.isValid("abc123", context);

        //then
        assertTrue(result);
        verifyNoInteractions(context);
    }

    @DisplayName("isValid returns false and builds violation for non-matching string")
    @Test
    void isValid_buildsConstraintViolationForInvalidString() {
        //given
        ArticleIdFormatValidator validator = new ArticleIdFormatValidator();
        ValidArticleIdFormat annotation = new ValidArticleIdFormat() {
            @Override public String pattern() { return "^[a-zA-Z0-9]+$"; }
            @Override public String message() { return "Must be alphanumeric"; }
            
            @Override
            public Class<?>[] groups () {
                return new Class[0];
            }
            
            @Override
            public Class<? extends Payload>[] payload () {
                return new Class[0];
            }
            
            @Override public Class<? extends Annotation> annotationType() { return ValidArticleIdFormat.class; }
        };
        validator.initialize(annotation);
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class);
        ConstraintValidatorContext.ConstraintViolationBuilder builder = mock(ConstraintValidatorContext.ConstraintViolationBuilder.class);
        when(context.buildConstraintViolationWithTemplate("Must be alphanumeric")).thenReturn(builder);

        //when
        boolean result = validator.isValid("ab$123", context);

        //then
        assertFalse(result);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("Must be alphanumeric");
    }

    @DisplayName("isValid throws NullPointerException for null input")
    @Test
    @SuppressWarnings("ConstantConditions")
    void isValid_throwsNPEForNull() {
        //given
        ArticleIdFormatValidator validator = new ArticleIdFormatValidator();
        ValidArticleIdFormat annotation = new ValidArticleIdFormat() {
            @Override public String pattern() { return "^[a-zA-Z0-9]+$"; }
            @Override public String message() { return "Must be alphanumeric"; }
            
            @Override
            public Class<?>[] groups () {
                return new Class[0];
            }
            
            @Override
            public Class<? extends Payload>[] payload () {
                return new Class[0];
            }
            
            @Override public Class<? extends Annotation> annotationType() { return ValidArticleIdFormat.class; }
        };
        validator.initialize(annotation);
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class);

        //when & then
        assertThrows(NullPointerException.class, () -> validator.isValid(null, context));
    }
}
