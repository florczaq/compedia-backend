package org.compedia.articles.services;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.compedia.articles.entities.Article;
import org.compedia.assets.services.AssetsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PdfOllamaService {

    // Possessive quantifiers (++) and atomic groups (?>…) prevent catastrophic backtracking
    private static final Pattern BULLET         = Pattern.compile("^[•◦▪▸‣–—-]\\s*+(.++)");
    private static final Pattern NUMBERED       = Pattern.compile("^\\d++[.)\\s]\\s*+.++");
    private static final Pattern ENDS_PUNCT     = Pattern.compile(".++[.,;?!]");
    private static final Pattern REAL_WORD      = Pattern.compile("\\p{L}{3,}");
    private static final Pattern ARTIFACT       = Pattern.compile("^[\\p{L}\\d]{1,2}(?:[\\s\\u00a0]+\\d+)*$");
    private static final Pattern ARTIFACT_PREFIX= Pattern.compile("^[\\p{L}\\d]{1,2}(?:[\\s\\u00a0]+\\d+)*[\\s\\u00a0]+(?=\\p{Lu}{2})");
    private static final Pattern PAGE_HEADER    = Pattern.compile("^[^\\n]{5,}+\\.{2,}+\\d++$|^\\S[^\\n]*[\\s\\u00a0]\\d{2,4}$");
    private static final Pattern SOFT_HYPHEN    = Pattern.compile("-\\n(\\S)");
    private static final Pattern UNICODE_SPACES = Pattern.compile("[\\u00a0\\u2009\\u202f\\u2007]");
    private static final Pattern CTRL_CHARS     = Pattern.compile("[\\p{Cc}&&[^\n\t]]");

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ollama.model:llava:7b-v1.6-mistral-q4_0}")
    private String ollamaModel;

    @Value("${pdf.import.ollama.max-scanned-pages:3}")
    private int maxScannedPages;

    @Value("${pdf.import.ollama.max-images:10}")
    private int maxImages;

    @Value("${ollama.num-ctx:2048}")
    private int ollamaNumCtx;

    @Value("${pdf.import.ollama.dpi:72}")
    private float renderDpi;

    private final AssetsService assetsService;
    private final ArticleService articleService;
    private final RestTemplate restTemplate;
    private final HttpHeaders jsonHeaders;

    public PdfOllamaService(
        AssetsService assetsService,
        ArticleService articleService,
        @Value("${pdf.import.ollama.timeout-seconds:120}") int timeoutSeconds
    ) {
        this.assetsService = assetsService;
        this.articleService = articleService;
        this.restTemplate = new RestTemplateBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(timeoutSeconds))
            .build();
        this.jsonHeaders = new HttpHeaders();
        this.jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
    }

    public Article importPdfAsArticle(MultipartFile pdf, String title, String complexity, String authorId) throws IOException {
        return importPdfAsArticle(pdf.getBytes(), title, complexity, authorId);
    }

    public Article importPdfAsArticle(byte[] pdfBytes, String title, String complexity, String authorId) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            Map<Integer, List<ImageAsset>> imagesByPage = extractEmbeddedImages(document);
            String markdown = convertPagesToMarkdown(document, imagesByPage);
            Article article = articleService.addArticle(title, markdown, authorId, complexity.toUpperCase(), List.of());
            imagesByPage.values().stream().flatMap(List::stream).forEach(img -> {
                try {
                    assetsService.uploadAssetMetadata(img.id(), img.name(), article.getId());
                } catch (Exception e) {
                    log.warn("Failed to register asset {} for article {}: {}", img.id(), article.getId(), e.getMessage());
                }
            });
            return article;
        }
    }

    private Map<Integer, List<ImageAsset>> extractEmbeddedImages(PDDocument document) {
        Map<Integer, List<ImageAsset>> result = new HashMap<>();
        int imageCounter = 1;
        int pageIndex = 0;
        for (PDPage page : document.getPages()) {
            if (imageCounter > maxImages) break;
            PDResources resources = page.getResources();
            if (resources != null) {
                imageCounter = extractPageImages(resources, pageIndex, imageCounter, result);
            }
            pageIndex++;
        }
        return result;
    }

    private int extractPageImages(PDResources resources, int pageIndex, int imageCounter,
                                   Map<Integer, List<ImageAsset>> result) {
        for (COSName name : resources.getXObjectNames()) {
            if (imageCounter > maxImages) break;
            try {
                PDXObject xObject = resources.getXObject(name);
                if (xObject instanceof PDImageXObject img) {
                    byte[] pngBytes = toBytes(img.getImage());
                    String assetId = assetsService.saveAssetFromBytes(pngBytes, "png");
                    result.computeIfAbsent(pageIndex, k -> new ArrayList<>())
                          .add(new ImageAsset(assetId, describeImage(pngBytes, imageCounter)));
                    imageCounter++;
                }
            } catch (Exception e) {
                log.warn("Skipping image XObject {}: {}", name, e.getMessage());
            }
        }
        return imageCounter;
    }

    private String convertPagesToMarkdown(PDDocument document,
                                           Map<Integer, List<ImageAsset>> imagesByPage) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        PDFRenderer renderer = null;
        StringBuilder markdown = new StringBuilder();
        int scannedPagesProcessed = 0;

        for (int i = 0; i < document.getNumberOfPages(); i++) {
            stripper.setStartPage(i + 1);
            stripper.setEndPage(i + 1);
            String pageText = stripper.getText(document).strip();

            String pageMarkdown = "";
            if (scannedPagesProcessed < maxScannedPages) {
                if (renderer == null) renderer = new PDFRenderer(document);
                BufferedImage pageImage = renderer.renderImageWithDPI(i, renderDpi);
                pageMarkdown = callOllama(toBytes(pageImage),
                    "Convert this document page to markdown. Preserve headings, lists, tables. Output only markdown, no explanation.");
                scannedPagesProcessed++;
            }

            if (!pageMarkdown.isBlank()) {
                markdown.append(pageMarkdown).append("\n\n");
            } else if (pageText.length() > 50) {
                markdown.append(inferMarkdown(pageText)).append("\n\n");
            } else {
                log.info("Page {} skipped: no vision result and no extracted text", i + 1);
            }

            for (ImageAsset img : imagesByPage.getOrDefault(i, List.of())) {
                markdown.append("![").append(img.name()).append("]")
                        .append("(/api/v1/articles/assets/").append(img.id()).append(")\n\n");
            }
        }
        return markdown.toString().strip();
    }

    private String inferMarkdown(String text) {
        String normalized = normalizeText(text);
        String[] lines = normalized.split("\n");
        double threshold = computeHeadingThreshold(lines);

        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < lines.length) {
            String line = ARTIFACT_PREFIX.matcher(lines[i].trim()).replaceFirst("");
            i += processLine(line, lines, i, threshold, result);
        }
        return result.toString().strip();
    }

    private String normalizeText(String text) {
        String nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC);
        String clean = CTRL_CHARS.matcher(nfkc).replaceAll("");
        String spaced = UNICODE_SPACES.matcher(clean).replaceAll(" ");
        return SOFT_HYPHEN.matcher(spaced).replaceAll("$1");
    }

    private double computeHeadingThreshold(String[] lines) {
        double avg = Arrays.stream(lines).filter(l -> !l.isBlank())
            .mapToInt(String::length).average().orElse(60);
        return Math.max(40, avg * 0.6);
    }

    private int processLine(String line, String[] lines, int i, double threshold, StringBuilder result) {
        if (line.isBlank()) {
            result.append("\n");
            return 1;
        }
        if (ARTIFACT.matcher(line).matches() || PAGE_HEADER.matcher(line).matches()) {
            return 1;
        }
        Matcher bullet = BULLET.matcher(line);
        if (bullet.matches()) {
            result.append("- ").append(bullet.group(1)).append("\n");
            return 1;
        }
        if (NUMBERED.matcher(line).matches()) {
            result.append(line).append("\n");
            return 1;
        }
        return processContentLine(line, lines, i, threshold, result);
    }

    private int processContentLine(String line, String[] lines, int i, double threshold, StringBuilder result) {
        if (isAllCapsHeading(line, threshold)) {
            return mergeHeading(line, lines, i, threshold, result);
        }
        result.append(line).append(" <br />\n");
        return 1;
    }

    private boolean isAllCapsHeading(String line, double threshold) {
        return line.length() < threshold
            && !ENDS_PUNCT.matcher(line).matches()
            && REAL_WORD.matcher(line).find()
            && line.equals(line.toUpperCase())
            && line.chars().anyMatch(Character::isLetter);
    }

    private int mergeHeading(String first, String[] lines, int start, double threshold, StringBuilder result) {
        StringBuilder heading = new StringBuilder(first);
        int j = start + 1;
        while (j < lines.length) {
            String next = lines[j].trim();
            boolean blank = next.isBlank();
            boolean continuation = !blank && isAllCapsHeading(next, threshold);
            if (!continuation) {
                if (blank) j++;
                break;
            }
            heading.append(" ").append(next);
            j++;
        }
        result.append("## ").append(heading).append("\n\n");
        return j - start;
    }

    private String describeImage(byte[] imageBytes, int counter) {
        try {
            String description = callOllama(imageBytes,
                "Look at this image carefully. What is the main subject? Reply with 2-4 words only, no punctuation, no explanation.");
            String trimmed = description.strip().lines().findFirst().orElse("").strip();
            if (trimmed.length() > 60) trimmed = trimmed.substring(0, 60).strip();
            return trimmed.isBlank() ? "image_" + counter : trimmed;
        } catch (Exception e) {
            log.warn("Failed to get AI name for image {}: {}", counter, e.getMessage());
            return "image_" + counter;
        }
    }

    private String callOllama(byte[] imageBytes, String prompt) {
        Map<String, Object> body = Map.of(
            "model", ollamaModel,
            "prompt", prompt,
            "images", List.of(Base64.getEncoder().encodeToString(imageBytes)),
            "stream", false,
            "options", Map.of("num_ctx", ollamaNumCtx)
        );
        try {
            Map<?, ?> response = restTemplate.postForObject(
                ollamaBaseUrl + "/api/generate",
                new HttpEntity<>(body, jsonHeaders),
                Map.class
            );
            if (response == null || response.get("response") == null) return "";
            return response.get("response").toString();
        } catch (Exception e) {
            log.error("Ollama API call failed: {}", e.getMessage());
            return "";
        }
    }

    private byte[] toBytes(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    private record ImageAsset(String id, String name) {}
}
