package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.assets.services.AssetsService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Imports the sample RSC correction notice (src/test/resources/FoodAndFacts.pdf) with the real service.
 * Needs a running Ollama with the vision model (docker compose up -d ollama ollama-init); the whole class
 * is skipped when it isn't reachable. Repositories are mocked, so no database is needed.
 */
@DisplayName("PdfOllamaService import of a real PDF")
class PdfOllamaServiceIntegrationTest {

    private static final String OLLAMA_URL = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
    private static final String MODEL = "llava:7b-v1.6-mistral-q4_0";

    private AssetsService assetsService;
    private ArticleService articleService;
    private PdfOllamaService service;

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
        assetsService = mock(AssetsService.class);
        articleService = mock(ArticleService.class);
        AtomicInteger assetCounter = new AtomicInteger();
        when(assetsService.saveAssetFromBytes(any(), eq("png")))
            .thenAnswer(invocation -> "asset-" + assetCounter.incrementAndGet());
        when(articleService.addArticle(any(), any(), any(), any(), any()))
            .thenReturn(new Article().setId("abc123"));

        service = new PdfOllamaService(assetsService, articleService, 120);
        ReflectionTestUtils.setField(service, "ollamaBaseUrl", OLLAMA_URL);
        ReflectionTestUtils.setField(service, "ollamaModel", MODEL);
        ReflectionTestUtils.setField(service, "maxScannedPages", 0);
        ReflectionTestUtils.setField(service, "maxImages", 10);
        ReflectionTestUtils.setField(service, "ollamaNumCtx", 2048);
        ReflectionTestUtils.setField(service, "renderDpi", 150f);
    }

    private String importSamplePdf() throws Exception {
        byte[] pdf;
        try (var in = getClass().getResourceAsStream("/FoodAndFacts.pdf")) {
            assertTrue(in != null, "FoodAndFacts.pdf is missing from the test resources");
            pdf = in.readAllBytes();
        }
        service.importPdfAsArticle(pdf, "Correction", "BEGINNER", "author-1");

        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(articleService).addArticle(eq("Correction"), content.capture(), eq("author-1"), any(), eq(List.of()));
        return content.getValue();
    }

    @DisplayName("Should import the text of the page")
    @Test
    void importsText() throws Exception {
        String markdown = importSamplePdf();
        System.out.println("----- imported markdown -----\n" + markdown + "\n-----------------------------");

        assertTrue(markdown.contains("Correction: From white to beige adipocytes"), markdown);
        assertTrue(markdown.contains("The correct figure and caption are as follows."), markdown);
        assertTrue(markdown.contains("Fig. 1 Distribution of three types of adipocytes"), markdown);
    }

    @DisplayName("Should escape markdown characters, such as the * after an author name")
    @Test
    void escapesMarkdown() throws Exception {
        assertTrue(importSamplePdf().contains("Chi-Tang Ho\\*a"));
    }

    @DisplayName("Should add the figures as 'Figure N' and skip images that are too small")
    @Test
    void addsFiguresWithGenericNames() throws Exception {
        String markdown = importSamplePdf();

        assertTrue(markdown.contains("![Figure 1](/api/v1/articles/assets/asset-1)"), markdown);
        assertTrue(markdown.contains("![Figure 2](/api/v1/articles/assets/asset-2)"), markdown);
        assertFalse(markdown.contains("Figure 3"), markdown);
    }

    @DisplayName("Should not add any text that is not in the PDF")
    @Test
    void doesNotInventText() throws Exception {
        String markdown = importSamplePdf();

        // everything outside image links must come from the text layer, so a vision-model transcription would add lines
        String withoutImages = markdown.replaceAll("!\\[[^]]*]\\([^)]*\\)", "").strip();
        long lines = withoutImages.lines().filter(line -> !line.isBlank()).count();
        assertTrue(lines < 25, "unexpectedly many lines (" + lines + "):\n" + withoutImages);
        assertEquals(-1, markdown.indexOf("Whey"));
    }
}
