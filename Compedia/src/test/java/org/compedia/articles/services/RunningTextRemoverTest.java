package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunningTextRemoverTest {

    @DisplayName("Should remove a running header from the middle of a sentence")
    @Test
    void removesTextInsideAParagraph() {
        String result = RunningTextRemover.remove(
            "Cells were grown Journal of Things in a medium.", List.of("Journal of Things"));

        assertEquals("Cells were grown in a medium.", result);
    }

    @DisplayName("Should drop a heading or paragraph that consists only of running text")
    @Test
    void dropsBlocksWithoutContent() {
        String result = RunningTextRemover.remove(
            "## Introduction\n\nFirst.\n\n## Journal of Things\n\nJournal of Things\n\nSecond.", List.of("Journal of Things"));

        assertEquals("## Introduction\n\nFirst.\n\nSecond.", result);
    }

    @DisplayName("Should match running text whatever page number it contains and however it is spaced")
    @Test
    void ignoresNumbersAndSpacing() {
        String result = RunningTextRemover.remove(
            "One. Journal 2019, 10, 1767 | 1767 Two. Journal 2019, 10, 1768 | 1768 Three.",
            List.of("Journal 2019, 10, 1767 | 1767"));

        assertEquals("One. Two. Three.", result);
    }

    @DisplayName("Should remove a long running line that is glued to the neighbouring words, and tolerate a lost number")
    @Test
    void removesGluedLongLines() {
        String result = RunningTextRemover.remove(
            "Accepted ManuscriptPublished on 21 June Downloaded on 6/24/2019 7:25:07 AM.View Article Online",
            List.of("Published on 21 June 2019. Downloaded on 6/24/2019 7:25:07 AM.", "View Article Online", "Accepted Manuscript"));

        assertEquals("", result);
    }

    @DisplayName("Should ignore running lines that are only numbers, which could match everywhere")
    @Test
    void ignoresLinesWithoutLetters() {
        String text = "## Abstract\n\nSee [16] and 1767.";

        assertEquals(text, RunningTextRemover.remove(text, List.of("1767", "10.1039", "2019 - 2020")));
    }

    @DisplayName("Should remove page markers even when nothing repeats")
    @Test
    void removesPageMarkers() {
        assertEquals("a combination of L. brevis", RunningTextRemover.remove("a combination Page 3 of 30 of L. brevis", List.of()));
    }

    @DisplayName("Should keep image links and leave words that only contain the running text alone")
    @Test
    void keepsImagesAndWholeWordsOnly() {
        String result = RunningTextRemover.remove(
            "![Figure 1](abc)\n\nSupreme Court of Things is a name.", List.of("Court of Thing"));

        assertEquals("![Figure 1](abc)\n\nSupreme Court of Things is a name.", result);
    }
}
