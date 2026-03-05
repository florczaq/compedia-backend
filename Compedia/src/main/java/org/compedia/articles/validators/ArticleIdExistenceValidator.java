package org.compedia.articles.validators;


import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.compedia.articles.annotations.ExistingArticle;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.exception.general.EntityNotFoundException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ArticleIdExistenceValidator implements ConstraintValidator<ExistingArticle, String> {
    private final ArticleRepository articleRepository;
    
    @Override
    public void initialize (ExistingArticle constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }
    
    @Override
    @SneakyThrows
    public boolean isValid (@NonNull String s, ConstraintValidatorContext constraintValidatorContext) {
        if (!articleRepository.existsById(s)) {
            throw new EntityNotFoundException("Article with id " + s + " does not exist");
        }
        return true;
    }
}
