package org.compedia.common.annotations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.compedia.common.annotations.validators.ArticleValidator;

import java.lang.annotation.*;

/**
 * Custom validation annotation to check if an article ID corresponds to an existing article.
 * This annotation can be applied to method parameters or fields that represent article IDs.
 */
@Constraint(validatedBy = ArticleValidator.class)
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ValidArticle {
    String message () default "Invalid article ID";
    
    Class<?>[] groups () default {};
    
    Class<? extends Payload>[] payload () default {};
}
