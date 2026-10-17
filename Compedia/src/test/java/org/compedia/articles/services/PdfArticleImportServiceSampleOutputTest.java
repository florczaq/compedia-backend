package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.assets.entities.AssetMetadata;
import org.compedia.assets.repositories.ArticleAssetRepository;
import org.compedia.assets.services.AssetsService;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Imports src/test/resources/FoodAndFacts.pdf the way the application does and keeps the result next to the PDF so
 * it can be inspected:
 * <ul>
 *   <li>src/test/resources/FoodAndFacts.md: the markdown that would be stored as the article content</li>
 *   <li>src/test/resources/assets/&lt;uuid&gt;.png: the images, saved by the real {@link AssetsService} under generated
 *       ids, exactly like the assets folder of the running backend</li>
 * </ul>
 * Only the database is mocked. Both outputs are recreated on every run (and are git-ignored).
 * Skipped unless Ollama with the vision model is reachable (docker compose up -d ollama ollama-init).
 */
@DisplayName("PdfArticleImportService import with the real asset storage")
class PdfArticleImportServiceSampleOutputTest {

    private static final String OLLAMA_URL = System.getenv().getOrDefault("OLLAMA_BASE_URL", "http://localhost:11434");
    private static final String MODEL = "llava:7b-v1.6-mistral-q4_0";
    private static final String GROBID_URL = System.getenv().getOrDefault("GROBID_URL", "http://localhost:8070");

    private static final Path RESOURCES = Path.of("src/test/resources");
    private static final Path PDF = RESOURCES.resolve("FoodAndFacts.pdf");
    private static final Path MARKDOWN = RESOURCES.resolve("FoodAndFacts.md");
    private static final Path ASSETS = RESOURCES.resolve("assets");

    private static final String AUTHOR_ID = "author-1";
    /** The PDF embeds 15 images; the 5 smaller than 40x40 px (cover-page bullets and swatches) are not imported. */
    private static final int EXPECTED_IMAGES = 10;
    private static final Pattern IMAGE_LINK = Pattern.compile("!\\[((?:Figure|Image) \\d+)]\\(([0-9a-f-]{36})\\)");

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

    @DisplayName("Should write the markdown and save every embedded image under a generated id")
    @Test
    void importsSamplePdfAndKeepsTheOutput() throws Exception {
        recreateAssetsDirectory();

        // Real asset storage: files go to src/test/resources/assets with generated UUIDs; only the database is mocked
        ArticleRepository articleRepository = mock(ArticleRepository.class);
        ArticleAssetRepository assetRepository = mock(ArticleAssetRepository.class);
        Article article = new Article().setId("abc123").setAuthor(new User().setId(AUTHOR_ID));
        when(articleRepository.findById("abc123")).thenReturn(Optional.of(article));
        when(assetRepository.findById(any())).thenReturn(Optional.empty());
        when(assetRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AssetsService assetsService = new AssetsService(articleRepository, assetRepository, new ConcurrentMapCacheManager("assets"));
        ReflectionTestUtils.setField(assetsService, "assetsPathRaw", ASSETS.toString());
        ReflectionTestUtils.invokeMethod(assetsService, "init");

        ArticleService articleService = mock(ArticleService.class);
        when(articleService.addArticle(any(), any(), any(), any(), any())).thenReturn(article);

        PdfArticleImportService service = new PdfArticleImportService(assetsService, articleService, new OllamaRequestQueue(1, 100, 2, 2000),
            new GrobidClient(true, GROBID_URL, 180), 300);
        ReflectionTestUtils.setField(service, "ollamaBaseUrl", OLLAMA_URL);
        ReflectionTestUtils.setField(service, "ollamaModel", MODEL);
        // the same values as application.properties
        ReflectionTestUtils.setField(service, "maxScannedPages", 0);
        ReflectionTestUtils.setField(service, "maxImages", 50);
        ReflectionTestUtils.setField(service, "ollamaNumCtx", 2048);
        ReflectionTestUtils.setField(service, "renderDpi", 150f);

        service.importPdfAsArticle(Files.readAllBytes(PDF), "FoodAndFacts", "BEGINNER", AUTHOR_ID);

        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(articleService).addArticle(eq("FoodAndFacts"), content.capture(), eq(AUTHOR_ID), any(), any());
        String markdown = content.getValue();
        Files.writeString(MARKDOWN, markdown);

        // every image link points to a stored PNG, and only the tiny decoration images were left out
        List<String[]> links = IMAGE_LINK.matcher(markdown).results().map(m -> new String[]{m.group(1), m.group(2)}).toList();
        assertEquals(EXPECTED_IMAGES, links.size(), "images in the markdown");
        assertTrue(!markdown.contains("/api/v1/articles/assets"), "images are referenced by id only, not by URL");
        for (String[] link : links) {
            Path file = ASSETS.resolve(link[1] + ".png");
            assertTrue(Files.isRegularFile(file), "missing asset file " + file);
            byte[] head = Files.readAllBytes(file);
            assertTrue(head.length > 8 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G', file + " is not a PNG");
        }
        assertEquals(EXPECTED_IMAGES, countFiles(ASSETS), "files in the assets folder");

        // and each image was registered for the article
        ArgumentCaptor<AssetMetadata> metadata = ArgumentCaptor.forClass(AssetMetadata.class);
        verify(assetRepository, times(EXPECTED_IMAGES)).save(metadata.capture());
        assertEquals(
            links.stream().map(link -> link[1]).collect(java.util.stream.Collectors.toSet()),
            metadata.getAllValues().stream().map(AssetMetadata::getId).collect(java.util.stream.Collectors.toSet()));
    }

    private static void recreateAssetsDirectory() throws IOException {
        Files.createDirectories(ASSETS);
        try (Stream<Path> files = Files.list(ASSETS)) {
            for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".png")).toList()) {
                Files.delete(file);
            }
        }
    }

    private static long countFiles(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).count();
        }
    }
}
