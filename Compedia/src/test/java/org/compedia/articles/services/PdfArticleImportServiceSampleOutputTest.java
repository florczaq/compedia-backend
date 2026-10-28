package org.compedia.articles.services;

import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.compedia.assets.entities.AssetMetadata;
import org.compedia.assets.repositories.ArticleAssetRepository;
import org.compedia.assets.services.AssetsService;
import org.compedia.users.entities.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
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

@EnabledIfEnvironmentVariable(named = "RUN_OLLAMA_TESTS", matches = "true")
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

        OllamaClient ollamaClient = new OllamaClient(new OllamaRequestQueue(1, 100, 2, 2000), OLLAMA_URL, MODEL, 2048, 300);
        PdfArticleImportService service = new PdfArticleImportService(
            assetsService, articleService, ollamaClient, new GrobidClient(true, GROBID_URL, 180));
        ReflectionTestUtils.setField(service, "maxScannedPages", 0);
        ReflectionTestUtils.setField(service, "maxImages", 50);
        ReflectionTestUtils.setField(service, "renderDpi", 150f);

        service.importPdfAsArticle(Files.readAllBytes(PDF), "FoodAndFacts", "BEGINNER", AUTHOR_ID);

        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(articleService).addArticle(eq("FoodAndFacts"), content.capture(), eq(AUTHOR_ID), any(), any());
        String markdown = content.getValue();
        Files.writeString(MARKDOWN, markdown);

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
