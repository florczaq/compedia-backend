package org.compedia.articles.services.fixture;

import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class ArticleHtmlFixtureService {

    public String loadArticleHtml() {
        try (InputStream inputStream = new ClassPathResource("fixtures/doi-article.html").getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load DOI HTML fixture", exception);
        }
    }
}
