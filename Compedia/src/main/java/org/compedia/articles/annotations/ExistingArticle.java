package org.compedia.articles.annotations;


import jakarta.validation.Constraint;
import org.compedia.articles.validators.ArticleIdExistenceValidator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ArticleIdExistenceValidator.class)
public @interface ExistingArticle {

}
