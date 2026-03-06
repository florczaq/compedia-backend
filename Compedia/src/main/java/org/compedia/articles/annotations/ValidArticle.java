package org.compedia.articles.annotations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.compedia.articles.validators.ArticleValidator;

import java.lang.annotation.*;

@Constraint(validatedBy = ArticleValidator.class)
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ValidArticle {
    String message () default "Invalid article ID";
    
    Class<?>[] groups () default {};
    
    Class<? extends Payload>[] payload () default {};
}
