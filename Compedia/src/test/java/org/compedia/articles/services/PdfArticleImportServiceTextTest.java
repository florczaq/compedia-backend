package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfArticleImportServiceTextTest {

    @DisplayName("Should strip the model's introduction")
    @Test
    void cleanModelOutputRemovesPreamble() {
        assertEquals("# Title\n\nBody",
            PdfArticleImportService.cleanModelOutput("Sure, here is the document page in markdown format:\n\n# Title\n\nBody"));
    }

    @DisplayName("Should strip a markdown code fence")
    @Test
    void cleanModelOutputRemovesCodeFence() {
        assertEquals("# Title\n\nBody", PdfArticleImportService.cleanModelOutput("```markdown\n# Title\n\nBody\n```"));
    }

    @DisplayName("Should leave real content alone")
    @Test
    void cleanModelOutputKeepsContent() {
        assertEquals("Here the results are shown.\nMore text.",
            PdfArticleImportService.cleanModelOutput("Here the results are shown.\nMore text."));
    }

    @DisplayName("Should join wrapped lines but keep headings and list items apart")
    @Test
    void toParagraphsJoinsWrappedLines() {
        String result = PdfArticleImportService.toParagraphs(List.of(
            "Introduction",
            "This sentence is wrapped over two lines of the page,",
            "and it ends here.",
            "- first item",
            "- second item"));

        assertEquals("Introduction\n\nThis sentence is wrapped over two lines of the page, and it ends here.\n\n- first item\n\n- second item", result);
    }

    @DisplayName("Should find lines repeated on most pages, ignoring page numbers")
    @Test
    void findRepeatedLinesDetectsHeadersAndFooters() {
        var repeated = PdfArticleImportService.findRepeatedLines(List.of(
            List.of("Journal of Things", "Text one", "Page 1 of 3"),
            List.of("Journal of Things", "Text two", "Page 2 of 3"),
            List.of("Journal of Things", "Text three", "Page 3 of 3")));

        assertTrue(repeated.contains("JournalofThings"));
        assertTrue(repeated.contains("Page#of#"));
        assertEquals(2, repeated.size());
    }

    @DisplayName("Should treat a footer printed with and without a space as the same line")
    @Test
    void findRepeatedLinesIgnoresWhitespace() {
        var repeated = PdfArticleImportService.findRepeatedLines(List.of(
            List.of("Text one", "Page 1 of 4 Food & Function"),
            List.of("Text two", "Page 2 of 4Food & Function"),
            List.of("Text three", "Page 3 of 4 Food & Function"),
            List.of("Text four", "Page 4 of 4Food & Function")));

        assertEquals(1, repeated.size());
    }

    @DisplayName("Should strip a page marker glued to the start or end of a line")
    @Test
    void stripPageMarkerRemovesGluedMarkers() {
        assertEquals("of L. brevis", PdfArticleImportService.stripPageMarker("Page 3 of 30 of L. brevis"));
        assertEquals("a combination", PdfArticleImportService.stripPageMarker("a combination Page 3 of 30"));
        assertEquals("page numbers are on page 3 of the form",
            PdfArticleImportService.stripPageMarker("page numbers are on page 3 of the form"));
    }

    @DisplayName("Should replace ligature characters")
    @Test
    void normalizeLigaturesReplacesLigatures() {
        assertEquals("profiles office", PdfArticleImportService.normalizeLigatures("proﬁles oﬀice"));
    }

    @DisplayName("Should escape markdown characters in text")
    @Test
    void escapeMarkdownEscapesFormatting() {
        assertEquals("a \\*b\\* \\[1\\] snake\\_case", PdfArticleImportService.escapeMarkdown("a *b* [1] snake_case"));
        assertEquals("\\# not a heading", PdfArticleImportService.escapeMarkdown("# not a heading"));
        assertEquals("3\\. *P", PdfArticleImportService.escapeMarkdown("3. *P").replace("\\*", "*"));
    }

    @DisplayName("Should not turn a wrapped line that starts with a number into a list item")
    @Test
    void toParagraphsKeepsWrappedNumberInParagraph() {
        String result = PdfArticleImportService.toParagraphs(List.of(
            "Results are expressed as the mean of replicates from independent experiments (n =",
            "3. *P<0.05 vs. control."));

        assertEquals("Results are expressed as the mean of replicates from independent experiments (n = 3\\. \\*P<0.05 vs. control.", result);
    }

    @DisplayName("Should keep a numbered list that starts after a finished paragraph")
    @Test
    void toParagraphsKeepsRealNumberedList() {
        String result = PdfArticleImportService.toParagraphs(List.of(
            "The steps are the following.",
            "1. Mix the samples",
            "2. Measure them"));

        assertEquals("The steps are the following.\n\n1. Mix the samples\n\n2. Measure them", result);
    }

    @DisplayName("Should join a word hyphenated at the end of a line")
    @Test
    void toParagraphsJoinsHyphenatedWord() {
        String result = PdfArticleImportService.toParagraphs(List.of(
            "All bacteria were cultured at 37 degrees under standard condi-",
            "tions that favour growth, as in earlier work."));

        assertEquals("All bacteria were cultured at 37 degrees under standard conditions that favour growth, as in earlier work.", result);
    }
}
