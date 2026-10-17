package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagSearchMatcherTest {

    private static final List<String> TAGS = List.of("medicine", "oncology", "computer science", "mathematics", "calculus", "data structures");

    private static Set<String> match(String query) {
        return TagSearchMatcher.matchingTags(query, TAGS);
    }

    @DisplayName("Should find a tag typed in another case or in the plural")
    @Test
    void ignoresCaseAndPlural() {
        assertEquals(Set.of("medicine"), match("Medicine"));
        assertEquals(Set.of("calculus"), match("CALCULUS"));
        assertEquals(Set.of("data structures"), match("data structure"));
    }

    @DisplayName("Should find a tag despite one wrong, missing or extra letter")
    @Test
    void toleratesOneTypo() {
        assertEquals(Set.of("oncology"), match("onkology"));
        assertEquals(Set.of("oncology"), match("oncolgy"));
        assertEquals(Set.of("oncology"), match("oncologyy"));
        assertEquals(Set.of("mathematics"), match("mathematcs"));
    }

    @DisplayName("Should find a tag despite two swapped letters")
    @Test
    void toleratesSwappedLetters() {
        assertEquals(Set.of("medicine"), match("mediicne"));
        assertEquals(Set.of("calculus"), match("calculsu"));
    }

    @DisplayName("Should find a tag with several words by one of its words, or by all of them in another order")
    @Test
    void matchesWordsOfMultiWordTags() {
        assertEquals(Set.of("computer science"), match("computer"));
        assertEquals(Set.of("computer science"), match("sciense"));
        assertEquals(Set.of("computer science"), match("computer-science"));
        assertEquals(Set.of("data structures"), match("structurs data"));
    }

    @DisplayName("Should find tags when the query has several words")
    @Test
    void matchesAnyWordOfTheQuery() {
        assertEquals(Set.of("oncology", "medicine"), match("medicin and onkology"));
    }

    @DisplayName("Should not match short words with typos, or unrelated words")
    @Test
    void doesNotGuessTooMuch() {
        assertTrue(match("cat").isEmpty());
        assertTrue(match("math").isEmpty());
        assertTrue(match("biology").isEmpty());
        assertTrue(match("  ").isEmpty());
        assertTrue(match(null).isEmpty());
    }
}
