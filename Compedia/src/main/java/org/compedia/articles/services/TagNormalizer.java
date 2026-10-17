package org.compedia.articles.services;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

final class TagNormalizer {
    private static final int MAX_TAG_LENGTH = 30;
    private static final int MAX_TAG_WORDS = 3;
    private static final int MIN_FUZZY_LENGTH = 5;
    private static final Pattern SEPARATORS = Pattern.compile("[,;\\n]");
    private static final Pattern PREFACE = Pattern.compile("^\\s*[^:\\n,]{1,50}:\\s*");
    private static final Pattern LEADING_MARKS = Pattern.compile("^[\\s\\-*\\u2022#\\d.)(\\[\\]]+");
    private static final Pattern QUOTES = Pattern.compile("[\"'`\\u201C\\u201D\\u2018\\u2019]");
    private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[.:;!?]+$");
    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9][a-z0-9 &+-]*$");
    private static final Pattern NOT_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]");

    private TagNormalizer() {}

    static List<String> normalize(String modelOutput, Collection<String> vocabulary, int maxTags, int maxNew) {
        if (modelOutput == null || modelOutput.isBlank()) return List.of();

        Map<String, String> known = new LinkedHashMap<>();
        for (String tag : vocabulary) known.putIfAbsent(key(tag), tag);

        Map<String, String> chosen = new LinkedHashMap<>();
        int newTags = 0;
        for (String candidate : candidates(modelOutput)) {
            if (chosen.size() >= maxTags) break;
            String existing = findExisting(candidate, known);
            String tag = existing != null ? existing : candidate;
            String identity = tag.toLowerCase(Locale.ROOT);
            if (chosen.containsKey(identity)) continue;
            if (existing == null) {
                if (newTags >= maxNew) continue;
                newTags++;
            }
            chosen.put(identity, tag);
        }
        return new ArrayList<>(chosen.values());
    }

    private static List<String> candidates(String modelOutput) {
        List<String> result = new ArrayList<>();
        boolean first = true;
        for (String part : SEPARATORS.split(PREFACE.matcher(modelOutput).replaceFirst(""))) {
            String tag = LEADING_MARKS.matcher(part).replaceFirst("");
            tag = QUOTES.matcher(tag).replaceAll("");
            tag = TRAILING_PUNCTUATION.matcher(tag).replaceFirst("");
            tag = tag.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (tag.isEmpty()) continue;
            boolean tooLong = tag.length() > MAX_TAG_LENGTH || tag.split(" ").length > MAX_TAG_WORDS;
            if (first && tooLong) return List.of();
            first = false;
            if (tooLong || !ALLOWED.matcher(tag).matches()) continue;
            result.add(tag);
        }
        return result;
    }

    private static String findExisting(String candidate, Map<String, String> known) {
        String candidateKey = key(candidate);
        String exact = known.get(candidateKey);
        if (exact != null) return exact;
        if (candidateKey.length() < MIN_FUZZY_LENGTH) return null;
        for (Map.Entry<String, String> entry : known.entrySet()) {
            if (entry.getKey().length() >= MIN_FUZZY_LENGTH && withinOneEdit(candidateKey, entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    static String key(String tag) {
        String letters = NOT_ALPHANUMERIC.matcher(tag.toLowerCase(Locale.ROOT)).replaceAll("");
        return letters.length() > 3 && letters.endsWith("s") ? letters.substring(0, letters.length() - 1) : letters;
    }

    static boolean withinOneEdit(String a, String b) {
        int lengthA = a.length();
        int lengthB = b.length();
        if (Math.abs(lengthA - lengthB) > 1) return false;
        int shortest = Math.min(lengthA, lengthB);
        int prefix = 0;
        while (prefix < shortest && a.charAt(prefix) == b.charAt(prefix)) prefix++;
        if (lengthA == lengthB) {
            int suffix = 0;
            while (suffix < shortest - prefix && a.charAt(lengthA - 1 - suffix) == b.charAt(lengthB - 1 - suffix)) suffix++;
            if (prefix + suffix >= lengthA - 1) return true;
            int middle = lengthA - prefix - suffix;
            return middle == 2 && a.charAt(prefix) == b.charAt(prefix + 1) && a.charAt(prefix + 1) == b.charAt(prefix);
        }
        String longer = lengthA > lengthB ? a : b;
        String shorter = lengthA > lengthB ? b : a;
        return longer.substring(prefix + 1).equals(shorter.substring(prefix));
    }
}
