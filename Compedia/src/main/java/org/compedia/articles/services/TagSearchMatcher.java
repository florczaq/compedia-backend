package org.compedia.articles.services;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class TagSearchMatcher {
    private static final int MIN_TOKEN_LENGTH = 3;
    private static final int MIN_FUZZY_LENGTH = 5;
    private static final Pattern QUERY_SEPARATORS = Pattern.compile("[\\s,;]+");
    private static final Pattern TAG_SEPARATORS = Pattern.compile("[\\s&+-]+");

    private TagSearchMatcher() {}

    static Set<String> matchingTags(String query, Collection<String> tags) {
        List<String> tokens = tokens(query);
        if (tokens.isEmpty()) return Set.of();
        String wholeKey = TagNormalizer.key(query);
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null && matches(tag, wholeKey, tokens)) result.add(tag);
        }
        return result;
    }

    private static boolean matches(String tag, String wholeKey, List<String> tokens) {
        String tagKey = TagNormalizer.key(tag);
        if (similar(wholeKey, tagKey)) return true;
        List<String> words = List.of(TAG_SEPARATORS.split(tag.toLowerCase(Locale.ROOT)));
        for (String token : tokens) {
            String tokenKey = TagNormalizer.key(token);
            if (similar(tokenKey, tagKey)) return true;
            for (String word : words) {
                if (similar(tokenKey, TagNormalizer.key(word))) return true;
            }
        }
        return false;
    }

    private static boolean similar(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        if (a.equals(b)) return true;
        return a.length() >= MIN_FUZZY_LENGTH && b.length() >= MIN_FUZZY_LENGTH && TagNormalizer.withinOneEdit(a, b);
    }

    private static List<String> tokens(String query) {
        if (query == null) return List.of();
        return List.of(QUERY_SEPARATORS.split(query.strip().toLowerCase(Locale.ROOT))).stream()
            .filter(token -> token.length() >= MIN_TOKEN_LENGTH)
            .toList();
    }
}
