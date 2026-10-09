package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfOllamaServiceTextTest {

    @DisplayName("Should strip the model's introduction")
    @Test
    void cleanModelOutputRemovesPreamble() {
        assertEquals("# Title\n\nBody",
            PdfOllamaService.cleanModelOutput("Sure, here is the document page in markdown format:\n\n# Title\n\nBody"));
    }

    @DisplayName("Should strip a markdown code fence")
    @Test
    void cleanModelOutputRemovesCodeFence() {
        assertEquals("# Title\n\nBody", PdfOllamaService.cleanModelOutput("```markdown\n# Title\n\nBody\n```"));
    }

    @DisplayName("Should leave real content alone")
    @Test
    void cleanModelOutputKeepsContent() {
        assertEquals("Here the results are shown.\nMore text.",
            PdfOllamaService.cleanModelOutput("Here the results are shown.\nMore text."));
    }

    @DisplayName("Should join wrapped lines but keep headings and list items apart")
    @Test
    void toParagraphsJoinsWrappedLines() {
        String result = PdfOllamaService.toParagraphs(List.of(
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
        var repeated = PdfOllamaService.findRepeatedLines(List.of(
            List.of("Journal of Things", "Text one", "Page 1 of 3"),
            List.of("Journal of Things", "Text two", "Page 2 of 3"),
            List.of("Journal of Things", "Text three", "Page 3 of 3")));

        assertTrue(repeated.contains("Journal of Things"));
        assertTrue(repeated.contains("Page # of #"));
        assertEquals(2, repeated.size());
    }
}
