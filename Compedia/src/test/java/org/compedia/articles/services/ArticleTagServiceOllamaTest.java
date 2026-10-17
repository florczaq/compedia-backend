package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "RUN_OLLAMA_TESTS", matches = "true")
@DisplayName("Tag generation with a real Ollama")
class ArticleTagServiceOllamaTest {

    private static final String OLLAMA_URL = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
    private static final String MODEL = "llava:7b-v1.6-mistral-q4_0";
    private static final List<String> VOCABULARY = List.of("probiotics", "cancer", "nutrition", "cell biology", "immunology");

    private ArticleService articleService;
    private ArticleTagService service;
    private Article article;

    @BeforeAll
    static void requireOllama() {
        boolean available;
        try {
            String tags = new RestTemplate().getForObject(OLLAMA_URL + "/api/tags", String.class);
            available = tags != null && tags.contains(MODEL);
        } catch (Exception e) {
            available = false;
        }
        assumeTrue(available, "Ollama with model " + MODEL + " is not available at " + OLLAMA_URL);
    }

    @BeforeEach
    void setUp() throws Exception {
        articleService = mock(ArticleService.class);
        ArticleRepository repository = mock(ArticleRepository.class);
        List<Object[]> usage = new ArrayList<>();
        for (int i = 0; i < VOCABULARY.size(); i++) usage.add(new Object[]{VOCABULARY.get(i), (long) (10 - i)});
        when(repository.findTagUsageExcluding(eq("abc123"), any(Pageable.class))).thenReturn(usage);

        article = new Article().setId("abc123").setAuthor(new User().setId("author-1"))
            .setTitle("Surface-layer protein from Lactobacillus acidophilus induces autophagic death in colon cancer cells")
            .setContent("""
                ## Abstract

                Surface-layer protein (Slp) derived from Lactobacillus acidophilus NCFM has been reported to possess
                multiple biological properties, including anti-inflammatory effects. Here we report that Slp suppresses
                the proliferation of HCT116 colon cancer cells and induces autophagic cell death through the ROS-mediated
                mTOR and JNK signaling pathways. These results suggest that probiotic bacteria may help prevent tumors.
                """)
            .setTags(new ArrayList<>(List.of("outdated tag")));
        when(articleService.getArticleById("abc123")).thenReturn(article);
        when(articleService.updateTags(eq("abc123"), eq("author-1"), any())).thenReturn(article);

        OllamaClient client = new OllamaClient(new OllamaRequestQueue(1, 10, 1, 1000), OLLAMA_URL, MODEL, 2048, 300);
        service = new ArticleTagService(articleService, repository, client, 4, 1, 80, 1500);
    }

    @SuppressWarnings("unchecked")
    private List<String> generate() throws Exception {
        service.generateTags("abc123", "author-1");
        ArgumentCaptor<List<String>> tags = ArgumentCaptor.forClass(List.class);
        verify(articleService, times(1)).updateTags(eq("abc123"), eq("author-1"), tags.capture());
        System.out.println("Generated tags: " + tags.getValue());
        return tags.getValue();
    }

    @DisplayName("Should add at most one new broad tag when no existing tag fits")
    @Test
    void addsAtMostOneNewTagForAnUnrelatedArticle() throws Exception {
        article.setTitle("How to bake a simple sourdough bread at home")
            .setContent("Mix flour, water, salt and an active sourdough starter. Let the dough rest for eight hours, "
                        + "fold it twice, shape the loaf and bake it in a hot Dutch oven for forty minutes until the crust is dark.");

        List<String> tags = generate();

        assertTrue(tags.size() >= 1 && tags.size() <= 4, "tags: " + tags);
        long newTags = tags.stream().filter(tag -> !VOCABULARY.contains(tag)).count();
        assertTrue(newTags <= 1, "more than one new tag: " + tags);
    }

    @DisplayName("Should choose a few lower-case tags and reuse the existing ones that fit")
    @Test
    void reusesExistingTags() throws Exception {
        List<String> tags = generate();

        assertTrue(tags.size() >= 1 && tags.size() <= 4, "tags: " + tags);
        tags.forEach(tag -> assertEquals(tag.toLowerCase(), tag));
        long newTags = tags.stream().filter(tag -> !VOCABULARY.contains(tag)).count();
        assertTrue(newTags <= 1, "more than one new tag: " + tags);
        assertTrue(tags.stream().anyMatch(VOCABULARY::contains), "no existing tag was reused: " + tags);
    }
}
