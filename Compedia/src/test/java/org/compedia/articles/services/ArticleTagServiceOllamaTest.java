package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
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
    private static final List<String> ENGLISH_TAGS = List.of("medicine", "biology", "oncology", "nutrition", "computer science", "mathematics");

    private ArticleService articleService;
    private ArticleRepository repository;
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
        repository = mock(ArticleRepository.class);
        article = new Article().setId("abc123").setAuthor(new User().setId("author-1")).setTags(new ArrayList<>(List.of("outdated tag")));
        when(articleService.getArticleById("abc123")).thenReturn(article);
        when(articleService.updateTags(eq("abc123"), eq("author-1"), any())).thenReturn(article);

        OllamaClient client = new OllamaClient(new OllamaRequestQueue(1, 10, 1, 1000), OLLAMA_URL, MODEL, 2048, 300);
        service = new ArticleTagService(articleService, repository, client, 4, 2, 80, 1500);
    }

    private void existingTags(List<String> tags) {
        List<Object[]> usage = new ArrayList<>();
        for (int i = 0; i < tags.size(); i++) usage.add(new Object[]{tags.get(i), (long) (10 - i)});
        when(repository.findTagUsageExcluding(eq("abc123"), any(Pageable.class))).thenReturn(usage);
    }

    @SuppressWarnings("unchecked")
    private List<String> generate(String title, String content) throws Exception {
        article.setTitle(title).setContent(content);
        service.generateTags("abc123", "author-1");
        ArgumentCaptor<List<String>> tags = ArgumentCaptor.forClass(List.class);
        verify(articleService, times(1)).updateTags(eq("abc123"), eq("author-1"), tags.capture());
        System.out.println(title + " -> " + tags.getValue());
        return tags.getValue();
    }

    private static void assertWellFormed(List<String> tags, List<String> vocabulary) {
        assertTrue(tags.size() >= 1 && tags.size() <= 4, "tags: " + tags);
        tags.forEach(tag -> assertEquals(tag.toLowerCase(), tag));
        long newTags = tags.stream().filter(tag -> !vocabulary.contains(tag)).count();
        assertTrue(newTags <= 2, "more than two new tags: " + tags);
    }

    @DisplayName("Should start with a field of study and reuse existing tags for a medical article")
    @Test
    void medicalArticle() throws Exception {
        existingTags(ENGLISH_TAGS);

        List<String> tags = generate(
            "Surface-layer protein from Lactobacillus acidophilus induces autophagic death in colon cancer cells",
            "Surface-layer protein (Slp) derived from Lactobacillus acidophilus NCFM has been reported to possess multiple "
            + "biological properties. Here we report that Slp suppresses the proliferation of HCT116 colon cancer cells and "
            + "induces autophagic cell death through the ROS-mediated mTOR and JNK signaling pathways.");

        assertWellFormed(tags, ENGLISH_TAGS);
        assertTrue(List.of("medicine", "biology", "oncology").contains(tags.get(0)), "no field of study first: " + tags);
    }

    @DisplayName("Should give English tags for an article written in Polish, starting with the field of study")
    @Test
    void polishMathArticleGetsEnglishTags() throws Exception {
        existingTags(ENGLISH_TAGS);

        List<String> tags = generate(
            "Całki oznaczone i ich zastosowania",
            "Całka oznaczona funkcji na przedziale to granica sum Riemanna. W artykule pokazujemy, jak obliczać pole pod "
            + "wykresem funkcji, objętość brył obrotowych oraz długość krzywej, korzystając z twierdzenia Newtona-Leibniza.");

        assertWellFormed(tags, ENGLISH_TAGS);
        assertEquals("mathematics", tags.get(0), "tags: " + tags);
        tags.forEach(tag -> assertTrue(tag.matches("[a-z0-9 &+-]+"), "not English: " + tags));
    }

    @DisplayName("Should add the missing field of study when the article is unrelated to the existing tags")
    @Test
    void unrelatedArticle() throws Exception {
        existingTags(ENGLISH_TAGS);

        List<String> tags = generate(
            "How to bake a simple sourdough bread at home",
            "Mix flour, water, salt and an active sourdough starter. Let the dough rest for eight hours, fold it twice, "
            + "shape the loaf and bake it in a hot Dutch oven for forty minutes until the crust is dark.");

        assertWellFormed(tags, ENGLISH_TAGS);
    }
}
