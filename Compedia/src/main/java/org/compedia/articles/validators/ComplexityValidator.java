package org.compedia.articles.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.constraints.NotNull;
import org.compedia.articles.annotations.ValidComplexity;
import org.compedia.articles.enums.ArticleComplexity;

public class ComplexityValidator implements ConstraintValidator<ValidComplexity, String> {
    private String message;
    
    @Override
    public void initialize (ValidComplexity constraintAnnotation) {
        message = constraintAnnotation.message();
    }
    
    @Override
    public boolean isValid (@NotNull String value, jakarta.validation.ConstraintValidatorContext context) {
        if (value.isBlank()) {
            context.disableDefaultConstraintViolation();
            context
              .buildConstraintViolationWithTemplate("Complexity cannot be blank or empty")
              .addConstraintViolation();
            return false;
        }
        
        try {
            ArticleComplexity.valueOf(value);
            return true;
        } catch (IllegalArgumentException e) {
            context.disableDefaultConstraintViolation();
            context
              .buildConstraintViolationWithTemplate(message)
              .addConstraintViolation();
            return false;
        }
    }
}
