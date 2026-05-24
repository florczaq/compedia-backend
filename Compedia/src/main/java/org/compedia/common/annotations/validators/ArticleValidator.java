package org.compedia.common.annotations.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.compedia.common.annotations.ValidArticle;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.general.EntityNotFoundException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class ArticleValidator implements ConstraintValidator<ValidArticle, String> {
    private static final Pattern PATTERN = Pattern.compile("^[a-zA-Z0-9]+$");
    private static final String FORMAT_MESSAGE = "Article ID must be exactly 6 alphanumeric characters.";

    private final ArticleRepository articleRepository;

    @Override
    @SneakyThrows
    public boolean isValid (@NonNull String s, ConstraintValidatorContext ctx) {
        if (s.length() != 6 || !PATTERN.matcher(s).matches()) {
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate(FORMAT_MESSAGE).addConstraintViolation();
            return false;
        }

        if (!articleRepository.existsById(s)) {
            throw new EntityNotFoundException("Article with id [" + s + "] does not exist");
        }

        return true;
    }
}

