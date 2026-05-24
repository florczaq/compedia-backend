package org.compedia.common.annotations.validators;

import jakarta.validation.ConstraintValidator;
import org.compedia.common.annotations.ValidComplexity;
import org.compedia.articles.enums.ArticleComplexity;

public class ComplexityValidator implements ConstraintValidator<ValidComplexity, String> {
    private String message;
    private boolean allowNull;
    private boolean allowBlank;
    
    @Override
    public void initialize (ValidComplexity constraintAnnotation) {
        this.message = constraintAnnotation.message();
        this.allowNull = constraintAnnotation.allowNull();
        this.allowBlank = constraintAnnotation.allowBlank();
    }
    
    @Override
    public boolean isValid (String value, jakarta.validation.ConstraintValidatorContext context) {
        if (!allowNull && value == null) {
            context.disableDefaultConstraintViolation();
            context
              .buildConstraintViolationWithTemplate("Complexity cannot be null")
              .addConstraintViolation();
            return false;
        } else {
            if (value == null) {
                return true; // If null is allowed, consider it valid
            }
        }
        
        if (!allowBlank && value.isBlank()) {
            context.disableDefaultConstraintViolation();
            context
              .buildConstraintViolationWithTemplate("Complexity cannot be blank or empty")
              .addConstraintViolation();
            return false;
        }
        if (value.isBlank()) {
            return true; // If blank is allowed, consider it valid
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
