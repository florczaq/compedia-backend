package org.compedia.articles.validators;


import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NonNull;
import org.compedia.articles.annotations.ValidArticleIdFormat;

import java.util.regex.Pattern;

public class ArticleIdFormatValidator implements ConstraintValidator<ValidArticleIdFormat, String> {
    private Pattern pattern;
    private String message;
    
    @Override
    public void initialize (ValidArticleIdFormat constraintAnnotation) {
        pattern = Pattern.compile(constraintAnnotation.pattern());
        message = constraintAnnotation.message();
    }
    
    @Override
    public boolean isValid (@NonNull String s, ConstraintValidatorContext constraintValidatorContext) {
        if (pattern.matcher(s).matches()) {
            return true;
        }
        constraintValidatorContext.disableDefaultConstraintViolation();
        constraintValidatorContext.buildConstraintViolationWithTemplate(message);
        
        return false;
    }
}
