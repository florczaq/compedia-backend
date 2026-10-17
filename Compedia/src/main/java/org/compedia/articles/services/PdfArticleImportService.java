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

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PdfArticleImportService {

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ollama.model:llava:7b-v1.6-mistral-q4_0}")
    private String ollamaModel;

    @Value("${pdf.import.ollama.max-scanned-pages:0}")
    private int maxScannedPages;

    @Value("${pdf.import.ollama.max-images:50}")
    private int maxImages;

    @Value("${ollama.num-ctx:2048}")
    private int ollamaNumCtx;

    @Value("${pdf.import.ollama.dpi:72}")
    private float renderDpi;

    private static final int MIN_TEXT_LAYER_CHARS = 50;
    /** Images smaller than this in both directions are layout decoration and are not imported. */
    private static final int MIN_IMAGE_SIDE_PX = 40;

    private final AssetsService assetsService;
    private final ArticleService articleService;
    private final OllamaRequestQueue ollamaQueue;
    private final GrobidClient grobidClient;
    private final RestTemplate restTemplate;
    private final HttpHeaders jsonHeaders;

    public PdfArticleImportService(
        AssetsService assetsService,
        ArticleService articleService,
        OllamaRequestQueue ollamaQueue,
        GrobidClient grobidClient,
        @Value("${pdf.import.ollama.timeout-seconds:120}") int timeoutSeconds
    ) {
        this.assetsService = assetsService;
        this.articleService = articleService;
        this.ollamaQueue = ollamaQueue;
        this.grobidClient = grobidClient;
        this.restTemplate = new RestTemplateBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(timeoutSeconds))
            .build();
        this.jsonHeaders = new HttpHeaders();
        this.jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
    }

    public Article importPdfAsArticle(byte[] pdfBytes, String title, String complexity, String authorId) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            Map<Integer, List<ExtractedImage>> imagesByPage = extractEmbeddedImages(document);
            // GROBID understands the structure of scientific articles; our own text extraction is the fallback
            String markdown = convertWithGrobid(document, pdfBytes, imagesByPage)
                .orElseGet(() -> convertPagesToMarkdownUnchecked(document, imagesByPage));
            Article article;
            try {
                article = articleService.addArticle(title, markdown, authorId, complexity.toUpperCase(), List.of());
            } catch (org.compedia.common.exceptions.article.IllegalArgumentCustomException e) {
                throw new IOException(e.getMessage(), e);
            }
            imagesByPage.values().stream().flatMap(List::stream).forEach(img -> {
                try {
                    assetsService.uploadAssetMetadata(img.id(), img.name(), article.getId(), authorId);
                } catch (Exception e) {
                    log.warn("Failed to register asset {} for article {}: {}", img.id(), article.getId(), e.getMessage());
                }
            });
            return article;
        }
    }

    private String convertPagesToMarkdownUnchecked(PDDocument document, Map<Integer, List<ExtractedImage>> imagesByPage) {
        try {
            return convertPagesToMarkdown(document, imagesByPage);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static final int MIN_GROBID_MARKDOWN_CHARS = 200;

    private Optional<String> convertWithGrobid(PDDocument document, byte[] pdfBytes, Map<Integer, List<ExtractedImage>> imagesByPage) {
        return grobidClient.processFullText(pdfBytes).flatMap(tei -> {
            try {
                FigureImageMatcher images = new FigureImageMatcher(imagesByPage, TeiMarkdownConverter.figures(tei));
                String markdown = TeiMarkdownConverter.convert(tei, images::render).markdown();
                String leftovers = images.renderUnplaced();
                String result = leftovers.isEmpty() ? markdown : markdown + "\n\n" + leftovers;
                result = RunningTextRemover.remove(result, runningLines(document));
                if (markdown.length() < MIN_GROBID_MARKDOWN_CHARS) {
                    log.warn("GROBID returned only {} characters, using the text layer instead", markdown.length());
                    return Optional.empty();
                }
                return Optional.of(result.strip());
            } catch (Exception e) {
                log.warn("Could not convert the GROBID result, using the text layer instead: {}", e.getMessage());
                return Optional.empty();
            }
        });
    }

    private Set<String> runningLines(PDDocument document) throws IOException {
        Set<String> originals = new HashSet<>();
        for (boolean sortByPosition : new boolean[]{false, true}) {
            List<List<String>> pageLines = extractPageLines(document, sortByPosition).stream()
                .map(lines -> lines.stream().map(PdfArticleImportService::stripPageMarker).filter(line -> !line.isBlank()).toList())
                .toList();
            Set<String> repeated = findRepeatedLines(pageLines);
            for (List<String> lines : pageLines) {
                for (String line : lines) {
                    if (repeated.contains(normalizeLine(line))) originals.add(line);
                }
            }
        }
        return originals;
    }

    private List<List<String>> extractPageLines(PDDocument document) throws IOException {
        return extractPageLines(document, false);
    }

    private List<List<String>> extractPageLines(PDDocument document, boolean sortByPosition) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setSortByPosition(sortByPosition);
        List<List<String>> pageLines = new ArrayList<>();
        for (int i = 0; i < document.getNumberOfPages(); i++) {
            stripper.setStartPage(i + 1);
            stripper.setEndPage(i + 1);
            pageLines.add(normalizeLigatures(stripper.getText(document)).strip().lines().map(String::strip).toList());
        }
        return pageLines;
    }

    private Map<Integer, List<ExtractedImage>> extractEmbeddedImages(PDDocument document) {
        Map<Integer, List<ExtractedImage>> result = new HashMap<>();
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
                                   Map<Integer, List<ExtractedImage>> result) {
        for (COSName name : resources.getXObjectNames()) {
            if (imageCounter > maxImages) break;
            try {
                PDXObject xObject = resources.getXObject(name);
                if (xObject instanceof PDImageXObject img) {
                    // bullets and color swatches of the page layout; they are not figures
                    if (img.getWidth() < MIN_IMAGE_SIDE_PX && img.getHeight() < MIN_IMAGE_SIDE_PX) continue;
                    byte[] pngBytes = toBytes(img.getImage());
                    String assetId = assetsService.saveAssetFromBytes(pngBytes, "png");
                    result.computeIfAbsent(pageIndex, k -> new ArrayList<>())
                          .add(new ExtractedImage(assetId, "Figure " + imageCounter));
                    imageCounter++;
                }
            } catch (Exception e) {
                log.warn("Skipping image XObject {}: {}", name, e.getMessage());
            }
        }
        return imageCounter;
    }

    private String convertPagesToMarkdown(PDDocument document,
                                           Map<Integer, List<ExtractedImage>> imagesByPage) throws IOException {
        int pageCount = document.getNumberOfPages();
        List<List<String>> pageLines = extractPageLines(document);
        Set<String> repeated = findRepeatedLines(pageLines);

        PDFRenderer renderer = null;
        StringBuilder markdown = new StringBuilder();
        int scannedPagesProcessed = 0;

        for (int i = 0; i < pageCount; i++) {
            // The text layer is exact, so it is preferred; the vision model only reads pages without one
            String pageText = toParagraphs(pageLines.get(i).stream()
                .filter(line -> !repeated.contains(normalizeLine(line)) && !isPageNumberLine(line))
                .map(PdfArticleImportService::stripPageMarker)
                .filter(line -> !line.isBlank())
                .toList());

            String pageMarkdown = pageText.length() >= MIN_TEXT_LAYER_CHARS ? pageText : "";
            // Pages with extracted images are figure pages, not scans: the model would invent text for them
            boolean hasImages = !imagesByPage.getOrDefault(i, List.of()).isEmpty();
            if (pageMarkdown.isEmpty() && !hasImages && scannedPagesProcessed < maxScannedPages) {
                if (renderer == null) renderer = new PDFRenderer(document);
                BufferedImage pageImage = renderer.renderImageWithDPI(i, renderDpi);
                pageMarkdown = cleanModelOutput(callOllama(toBytes(pageImage),
                    "Convert this document page to markdown. Preserve headings and tables. Convert all bullet points and dots to markdown list items (- item). Output only the markdown of the page, with no introduction and no explanation. Do not invent text that is not on the page."));
                scannedPagesProcessed++;
            }

            if (!pageMarkdown.isBlank()) {
                markdown.append(pageMarkdown).append("\n\n");
            } else {
                log.info("Page {} skipped: no text layer and no vision result", i + 1);
            }

            for (ExtractedImage img : imagesByPage.getOrDefault(i, List.of())) {
                // only the asset id: the frontend turns it into the asset URL
                markdown.append("![").append(img.name()).append("]")
                        .append("(").append(img.id()).append(")\n\n");
            }
        }
        return markdown.toString().strip();
    }

    private static final Pattern MODEL_PREAMBLE = Pattern.compile(
        "(?is)^\\s*(sure|certainly|okay|ok|here)\\b[^\\n]*?(markdown|document|page|text)[^\\n]*:\\s*\\n");
    private static final Pattern PAGE_NUMBER_LINE = Pattern.compile(
        "(?i)^(page\\s+)?\\d{1,4}(\\s*(of|/)\\s*\\d{1,4})?$");

    /** Removes "Sure, here is the page in markdown:" style introductions and code fences added by the model. */
    static String cleanModelOutput(String output) {
        if (output == null) return "";
        String text = output.strip();
        text = MODEL_PREAMBLE.matcher(text).replaceFirst("").strip();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```[a-zA-Z]*\\s*\\n?", "");
            text = text.replaceFirst("\\n?```\\s*$", "");
        }
        return text.strip();
    }

    /** Lines that appear on more than half of the pages (running headers and footers, watermarks). */
    static Set<String> findRepeatedLines(List<List<String>> pageLines) {
        Set<String> repeated = new HashSet<>();
        if (pageLines.size() < 3) return repeated;
        Map<String, Integer> pagesPerLine = new HashMap<>();
        for (List<String> lines : pageLines) {
            for (String line : new HashSet<>(lines.stream().map(PdfArticleImportService::normalizeLine).toList())) {
                if (!line.isEmpty()) pagesPerLine.merge(line, 1, Integer::sum);
            }
        }
        pagesPerLine.forEach((line, count) -> {
            if (count > pageLines.size() / 2) repeated.add(line);
        });
        return repeated;
    }

    /**
     * Page numbers differ between pages, so digits are ignored when comparing lines. Whitespace is ignored
     * too, because the same footer is often printed with and without a space on odd and even pages.
     */
    private static String normalizeLine(String line) {
        return line.replaceAll("\\d+", "#").replaceAll("\\s+", "");
    }

    private static final Pattern PAGE_MARKER_START = Pattern.compile("(?i)^page\\s*\\d{1,4}\\s*of\\s*\\d{1,4}\\b\\s*");
    private static final Pattern PAGE_MARKER_END = Pattern.compile("(?i)\\s*\\bpage\\s*\\d{1,4}\\s*of\\s*\\d{1,4}$");

    /** Removes a "Page N of M" marker at the start or end of a line, where it is glued to other text. */
    static String stripPageMarker(String line) {
        String stripped = PAGE_MARKER_START.matcher(line).replaceFirst("");
        return PAGE_MARKER_END.matcher(stripped).replaceFirst("").strip();
    }

    /** Replaces typographic ligature characters (fi, fl, ...) with plain letters. */
    static String normalizeLigatures(String text) {
        return text
            .replace("ﬀ", "ff").replace("ﬁ", "fi").replace("ﬂ", "fl")
            .replace("ﬃ", "ffi").replace("ﬄ", "ffl").replace("ﬅ", "st").replace("ﬆ", "st");
    }

    private static boolean isPageNumberLine(String line) {
        return PAGE_NUMBER_LINE.matcher(line).matches();
    }

    /**
     * Joins the wrapped lines of the text layer into paragraphs. A paragraph ends at a blank line,
     * after a line that ends a sentence, or before a list item; short lines (headings) stand alone.
     */
    static String toParagraphs(List<String> lines) {
        StringBuilder out = new StringBuilder();
        StringBuilder paragraph = new StringBuilder();
        for (String line : lines) {
            if (line.isBlank()) {
                flush(out, paragraph);
                continue;
            }
            boolean listItem = isListItem(line, paragraph);
            if (paragraph.length() > 0 && (listItem || endsParagraph(paragraph))) {
                flush(out, paragraph);
            }
            if (paragraph.length() > 0) {
                if (continuesHyphenatedWord(paragraph, line)) {
                    paragraph.setLength(paragraph.length() - 1);
                } else {
                    paragraph.append(' ');
                }
            }
            paragraph.append(listItem ? escapeListItem(line) : escapeMarkdown(line));
        }
        flush(out, paragraph);
        return out.toString().strip();
    }

    private static final Pattern BULLET_ITEM = Pattern.compile("^([-•*])\\s+(.*)$");
    private static final Pattern NUMBERED_ITEM = Pattern.compile("^(\\d+[.)])\\s+(.*)$");

    /**
     * Bullets are always list items. A numbered line is one only where a paragraph could start; otherwise it is
     * the continuation of a wrapped line ("n = 3. *P&lt;0.05" wrapped after "n =") and must not become a list.
     */
    private static boolean isListItem(String line, CharSequence paragraph) {
        if (BULLET_ITEM.matcher(line).matches()) return true;
        return NUMBERED_ITEM.matcher(line).matches() && (paragraph.length() == 0 || endsParagraph(paragraph));
    }

    private static String escapeListItem(String line) {
        var bullet = BULLET_ITEM.matcher(line);
        if (bullet.matches()) return bullet.group(1) + " " + escapeInline(bullet.group(2));
        var numbered = NUMBERED_ITEM.matcher(line);
        if (numbered.matches()) return numbered.group(1) + " " + escapeInline(numbered.group(2));
        return escapeInline(line);
    }

    /** Escapes text that markdown would otherwise read as formatting, headings, quotes or list markers. */
    static String escapeMarkdown(String line) {
        String escaped = escapeInline(line);
        if (escaped.startsWith("#") || escaped.startsWith(">")) {
            return "\\" + escaped;
        }
        return escaped.replaceFirst("^(\\d+)([.)])(\\s)", "$1\\\\$2$3");
    }

    private static String escapeInline(String text) {
        return text.replaceAll("([\\\\*_\\[\\]])", "\\\\$1");
    }

    /** A line ending in "-" after a letter, followed by a line starting in lowercase, is one word split over two lines. */
    private static boolean continuesHyphenatedWord(CharSequence paragraph, String nextLine) {
        int length = paragraph.length();
        return length >= 2
               && paragraph.charAt(length - 1) == '-'
               && Character.isLetter(paragraph.charAt(length - 2))
               && Character.isLowerCase(nextLine.charAt(0));
    }

    private static boolean endsParagraph(CharSequence paragraph) {
        String text = paragraph.toString();
        char last = text.charAt(text.length() - 1);
        boolean sentenceEnd = last == '.' || last == '!' || last == '?' || last == ':';
        return sentenceEnd || text.length() < 40;
    }

    private static void flush(StringBuilder out, StringBuilder paragraph) {
        if (paragraph.length() == 0) return;
        out.append(paragraph).append("\n\n");
        paragraph.setLength(0);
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
            // The queue sends one request at a time (see OllamaRequestQueue) and retries failed ones
            return ollamaQueue.call(() -> {
                Map<?, ?> response = restTemplate.postForObject(
                    ollamaBaseUrl + "/api/generate",
                    new HttpEntity<>(body, jsonHeaders),
                    Map.class
                );
                if (response == null || response.get("response") == null) return "";
                return response.get("response").toString();
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Ollama API call interrupted");
            return "";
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

}