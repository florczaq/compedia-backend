package org.compedia.common.annotations.validators;


import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NonNull;
import org.compedia.common.annotations.ValidArticleIdFormat;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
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
        if (s.length() == 6 && pattern.matcher(s).matches()) {
            return true;
        }
        constraintValidatorContext.disableDefaultConstraintViolation();
        constraintValidatorContext.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        
        return false;
    }
}
