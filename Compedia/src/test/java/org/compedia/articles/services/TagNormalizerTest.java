package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagNormalizerTest {

    private static final List<String> VOCABULARY = List.of("Probiotics", "cancer", "nutrition", "cell biology");

    private static List<String> normalize(String output) {
        return TagNormalizer.normalize(output, VOCABULARY, 4, 1);
    }

    @DisplayName("Should split a comma-separated answer and lower-case the new tags")
    @Test
    void splitsAndLowerCases() {
        assertEquals(List.of("genetics"), TagNormalizer.normalize("Genetics", List.of(), 4, 1));
        assertEquals(List.of("genetics", "ecology", "soil"), TagNormalizer.normalize("Genetics, Ecology, Soil", List.of(), 4, 3));
    }

    @DisplayName("Should strip labels, bullets, numbering, quotes and trailing punctuation")
    @Test
    void cleansTheAnswer() {
        assertEquals(List.of("cancer", "nutrition"), normalize("Tags: \"Cancer\", 'Nutrition'."));
        assertEquals(List.of("cancer", "nutrition"), normalize("1. Cancer\n2) nutrition"));
        assertEquals(List.of("cancer", "nutrition"), normalize("- cancer\n* nutrition\n"));
    }

    @DisplayName("Should use the spelling of an existing tag, ignoring case and punctuation")
    @Test
    void reusesExistingTags() {
        assertEquals(List.of("Probiotics", "cell biology"), normalize("probiotics, Cell-Biology"));
    }

    @DisplayName("Should treat a plural or a one-letter variant as the existing tag")
    @Test
    void mapsNearDuplicatesToExistingTags() {
        assertEquals(List.of("Probiotics"), normalize("probiotic"));
        assertEquals(List.of("cancer"), normalize("cancers"));
        assertEquals(List.of("nutrition"), normalize("nutriton"));
    }

    @DisplayName("Should not merge short or clearly different tags")
    @Test
    void keepsDifferentTagsApart() {
        assertEquals(List.of("diet"), TagNormalizer.normalize("diet", List.of("dirt"), 4, 1));
        assertEquals(List.of("genetics"), TagNormalizer.normalize("genetics", List.of("genomics"), 4, 1));
    }

    @DisplayName("Should accept at most the allowed number of new tags and keep the existing ones")
    @Test
    void limitsNewTags() {
        assertEquals(List.of("cancer", "genetics"), normalize("cancer, genetics, ecology, soil"));
        assertEquals(List.of("cancer", "genetics", "ecology"), TagNormalizer.normalize("cancer, genetics, ecology", VOCABULARY, 4, 2));
    }

    @DisplayName("Should return at most the allowed number of tags, in the order given")
    @Test
    void limitsTotalTags() {
        assertEquals(List.of("cancer", "nutrition", "Probiotics", "cell biology"),
            normalize("cancer, nutrition, probiotics, cell biology, genetics"));
    }

    @DisplayName("Should drop duplicates, even when they differ only by case or by a plural")
    @Test
    void dropsDuplicates() {
        assertEquals(List.of("cancer"), normalize("cancer, Cancer, cancers"));
    }

    @DisplayName("Should drop tags that are too long, have too many words or contain odd characters")
    @Test
    void dropsUnusableTags() {
        assertEquals(List.of("cancer"), normalize(
            "cancer, a very long tag about many things, this is four words, http://example.com, a:b"));
        assertEquals(List.of("cancer"), normalize("cancer, , ,"));
    }

    @DisplayName("Should skip a short introduction before the list")
    @Test
    void skipsIntroduction() {
        assertEquals(List.of("cancer", "nutrition"), normalize("Here are the tags: cancer, nutrition"));
        assertEquals(List.of("cancer", "nutrition"), normalize("Tags:\n- cancer\n- nutrition"));
    }

    @DisplayName("Should return nothing when the answer is a sentence instead of a list of tags")
    @Test
    void rejectsProse() {
        assertTrue(normalize("I cannot determine suitable tags for this text, sorry.").isEmpty());
        assertTrue(normalize("This article is about the effect of bacteria on cells and cancer").isEmpty());
    }

    @DisplayName("Should drop tags written with letters that are not English, such as Polish ones")
    @Test
    void dropsNonEnglishLetters() {
        assertEquals(List.of("mathematics"), TagNormalizer.normalize("mathematics, całki, zażółć", List.of(), 4, 3));
    }

    @DisplayName("Should return nothing for an empty answer")
    @Test
    void handlesEmptyAnswer() {
        assertTrue(normalize("").isEmpty());
        assertTrue(normalize("   \n").isEmpty());
        assertTrue(TagNormalizer.normalize(null, VOCABULARY, 4, 1).isEmpty());
    }

    @DisplayName("Should work without any existing tags")
    @Test
    void worksWithoutVocabulary() {
        assertEquals(List.of("history"), TagNormalizer.normalize("history, art", List.of(), 4, 1));
    }

    @DisplayName("Should compare words within one edit")
    @Test
    void withinOneEdit() {
        assertTrue(TagNormalizer.withinOneEdit("probiotic", "probiotics"));
        assertTrue(TagNormalizer.withinOneEdit("nutriton", "nutrition"));
        assertTrue(TagNormalizer.withinOneEdit("cancer", "cancor"));
        assertTrue(TagNormalizer.withinOneEdit("cancer", "cancer"));
        assertTrue(TagNormalizer.withinOneEdit("cancre", "cancer"));
        assertFalse(TagNormalizer.withinOneEdit("cancrx", "cancer"));
        assertFalse(TagNormalizer.withinOneEdit("cancer", "cancel2"));
        assertFalse(TagNormalizer.withinOneEdit("genetics", "genomics"));
        assertFalse(TagNormalizer.withinOneEdit("abc", "abcde"));
    }
}
