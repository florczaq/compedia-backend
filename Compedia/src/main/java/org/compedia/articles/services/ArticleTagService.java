package org.compedia.articles.services;

import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.common.exceptions.UnsuccessfulOperationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Service
public class ArticleTagService {
    public static final String TAGS_UNAVAILABLE = "TAGS_UNAVAILABLE";

    private static final Pattern IMAGE = Pattern.compile("!\\[[^]]*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^]]*)]\\([^)]*\\)");
    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private static final Pattern MARKUP = Pattern.compile("[#*_`>|~]+");

    private final ArticleService articleService;
    private final ArticleRepository articleRepository;
    private final OllamaClient ollamaClient;
    private final int maxTags;
    private final int maxNewTags;
    private final int vocabularySize;
    private final int excerptChars;

    public ArticleTagService(
        ArticleService articleService,
        ArticleRepository articleRepository,
        OllamaClient ollamaClient,
        @Value("${article.tags.max:4}") int maxTags,
        @Value("${article.tags.max-new:1}") int maxNewTags,
        @Value("${article.tags.vocabulary-size:80}") int vocabularySize,
        @Value("${article.tags.excerpt-chars:1500}") int excerptChars
    ) {
        this.articleService = articleService;
        this.articleRepository = articleRepository;
        this.ollamaClient = ollamaClient;
        this.maxTags = maxTags;
        this.maxNewTags = maxNewTags;
        this.vocabularySize = vocabularySize;
        this.excerptChars = excerptChars;
    }

    public Article generateTags(String articleId, String requesterUserId)
        throws EntityNotFoundException, ForbiddenOperationException, UnsuccessfulOperationException {
        Article article = articleService.getArticleById(articleId);
        String authorId = article.getAuthor() != null ? article.getAuthor().getId() : null;
        if (authorId == null || !authorId.equals(requesterUserId)) {
            throw new ForbiddenOperationException("Only the article author can generate tags for this article");
        }

        List<String> vocabulary = existingTags(articleId);
        String prompt = buildPrompt(article.getTitle(), article.getContent(), vocabulary, maxTags, maxNewTags, excerptChars);
        String answer = ollamaClient.generate(prompt, List.of()).orElseThrow(ArticleTagService::unavailable);
        List<String> tags = TagNormalizer.normalize(answer, vocabulary, maxTags, maxNewTags);
        if (tags.isEmpty()) {
            log.warn("Ollama returned no usable tags for article {}: {}", articleId, answer);
            throw unavailable();
        }
        return articleService.updateTags(articleId, requesterUserId, tags);
    }

    private List<String> existingTags(String articleId) {
        return articleRepository.findTagUsageExcluding(articleId, PageRequest.of(0, vocabularySize)).stream()
            .map(row -> (String) row[0])
            .toList();
    }

    private static UnsuccessfulOperationException unavailable() {
        return new UnsuccessfulOperationException("Could not generate tags, try again later", TAGS_UNAVAILABLE);
    }

    static String buildPrompt(String title, String content, List<String> vocabulary, int maxTags, int maxNewTags, int excerptChars) {
        String existing = vocabulary.isEmpty() ? "none yet" : String.join(", ", vocabulary);
        return """
            You label the articles of a knowledge base with tags, so that readers can browse them by topic.
            Existing tags: %s.
            Choose 2 to %d tags for the article below.
            Rules:
            - Use existing tags whenever they fit the article.
            - Add a new tag only if no existing tag fits. Add at most %d new tag(s), and make each one a broad topic of one or two words, never a specific name, method or detail.
            - Write the tags in lower case, in the language of the existing tags (or of the article if there are none).
            - Answer with the tags separated by commas and nothing else.

            Title: %s

            Text: %s
            """.formatted(existing, maxTags, maxNewTags, title == null ? "" : title.strip(), excerpt(content, excerptChars));
    }

    static String excerpt(String markdown, int maxChars) {
        if (markdown == null) return "";
        String text = IMAGE.matcher(markdown).replaceAll(" ");
        text = LINK.matcher(text).replaceAll("$1");
        text = URL.matcher(text).replaceAll(" ");
        text = MARKUP.matcher(text).replaceAll(" ");
        text = text.replaceAll("\\s+", " ").strip();
        if (text.length() <= maxChars) return text;
        int cut = text.lastIndexOf(' ', maxChars);
        return text.substring(0, cut > maxChars / 2 ? cut : maxChars);
    }
}
