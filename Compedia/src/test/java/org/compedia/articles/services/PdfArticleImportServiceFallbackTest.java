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
import java.util.regex.Pattern;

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
 * Imports the sample 30-page RSC Accepted Manuscript (src/test/resources/FoodAndFacts.pdf) with the real service,
 * with GROBID switched off, so this checks the fallback that reads the PDF's own text layer.
 * Needs a running Ollama with the vision model (docker compose up -d ollama ollama-init); the whole class
 * is skipped when it isn't reachable. Repositories are mocked, so no database is needed.
 */
@DisplayName("PdfArticleImportService import of a real PDF")
class PdfArticleImportServiceFallbackTest {

    private static final String OLLAMA_URL = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
    private static final String MODEL = "llava:7b-v1.6-mistral-q4_0";

    private AssetsService assetsService;
    private ArticleService articleService;
    private PdfArticleImportService service;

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

        service = new PdfArticleImportService(assetsService, articleService, new OllamaRequestQueue(1, 100, 0, 0), GrobidClient.disabled(), 120);
        ReflectionTestUtils.setField(service, "ollamaBaseUrl", OLLAMA_URL);
        ReflectionTestUtils.setField(service, "ollamaModel", MODEL);
        ReflectionTestUtils.setField(service, "maxScannedPages", 0);
        ReflectionTestUtils.setField(service, "maxImages", 50);
        ReflectionTestUtils.setField(service, "ollamaNumCtx", 2048);
        ReflectionTestUtils.setField(service, "renderDpi", 150f);
    }

    private String importSamplePdf() throws Exception {
        byte[] pdf;
        try (var in = getClass().getResourceAsStream("/FoodAndFacts.pdf")) {
            assertTrue(in != null, "FoodAndFacts.pdf is missing from the test resources");
            pdf = in.readAllBytes();
        }
        service.importPdfAsArticle(pdf, "Slp and autophagy", "BEGINNER", "author-1");

        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(articleService).addArticle(eq("Slp and autophagy"), content.capture(), eq("author-1"), any(), eq(List.of()));
        return content.getValue();
    }

    @DisplayName("Should import the text layer of the paper")
    @Test
    void importsText() throws Exception {
        String markdown = importSamplePdf();

        assertTrue(markdown.contains("Surface-layer protein from Lactobacillus acidophilus NCFM induces autophagic"), markdown);
        assertTrue(markdown.contains("Abstract"), markdown);
        assertTrue(markdown.contains("Materials and methods"), markdown);
        assertTrue(markdown.length() > 30_000, "only " + markdown.length() + " characters imported");
    }

    @DisplayName("Should remove the 'Page N of 30 Food & Function' footers from all pages")
    @Test
    void removesRunningFooters() throws Exception {
        String markdown = importSamplePdf();

        assertFalse(Pattern.compile("(?i)page\\s*\\d+\\s*of\\s*\\d+").matcher(markdown).find(), "page footer left in the text");
        // the cover page prints the journal name once; the footer used to add it about 30 more times
        assertTrue(Pattern.compile("Food\\s*&\\s*Function").matcher(markdown).results().count() <= 2);
    }

    @DisplayName("Should escape markdown characters, such as the * before the corresponding author")
    @Test
    void escapesMarkdown() throws Exception {
        assertTrue(importSamplePdf().contains("\\*Corresponding author"));
    }

    @DisplayName("Should add the figures as 'Figure N' links to stored assets")
    @Test
    void addsFiguresWithGenericNames() throws Exception {
        String markdown = importSamplePdf();

        // 7 figures on pages 25-31, plus the logo and two rules of the cover page (images under 40x40 px are skipped)
        // an image is referenced by its asset id only, not by a URL
        long figures = Pattern.compile("!\\[Figure \\d+]\\(asset-\\d+\\)").matcher(markdown).results().count();
        assertTrue(figures >= 7, "found " + figures + " figures");
        assertTrue(markdown.contains("![Figure 7](asset-7)"), markdown);
        assertFalse(markdown.contains("/api/v1/articles/assets"), "the markdown must not contain asset URLs");
    }

    @DisplayName("Should not add any text that is not in the PDF")
    @Test
    void doesNotInventText() throws Exception {
        String markdown = importSamplePdf();

        // the vision model used to invent a table of protein calories for the figure pages
        assertEquals(-1, markdown.indexOf("Whey"));
        assertEquals(-1, markdown.toLowerCase().indexOf("casein"));
        assertEquals(-1, markdown.toLowerCase().indexOf("calories"));
    }

    @DisplayName("Should not send figure pages to the vision model even when scanned-page OCR is enabled")
    @Test
    void doesNotOcrFigurePagesWhenOcrIsEnabled() throws Exception {
        ReflectionTestUtils.setField(service, "maxScannedPages", 3);

        String markdown = importSamplePdf();

        assertEquals(-1, markdown.indexOf("Whey"));
        assertEquals(-1, markdown.toLowerCase().indexOf("calories"));
        assertTrue(Pattern.compile("!\\[Figure \\d+]").matcher(markdown).results().count() >= 7);
    }
}
