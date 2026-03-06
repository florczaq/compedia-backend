package org.compedia.articles.annotations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.compedia.articles.validators.ArticleIdFormatValidator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


@Target({ElementType.ANNOTATION_TYPE, ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ArticleIdFormatValidator.class)
public @interface ValidArticleIdFormat {
    String pattern () default "^[a-zA-Z0-9]+$";
    
    String message () default "Article ID must be exactly 6 alphanumeric characters.";
    
    Class<?>[] groups () default {};
    
    Class<? extends Payload>[] payload () default {};
}
