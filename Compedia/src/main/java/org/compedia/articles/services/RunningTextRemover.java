package org.compedia.articles.services;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Removes running headers, footers, watermarks and page markers ("Page 3 of 30") from converted markdown. The texts to
 * remove are the lines that repeat on most pages of the PDF; they are not content, but converters that look at the
 * page layout often keep them, even in the middle of a sentence. Numbers in a line (page numbers, dates) match any
 * number, and a token without letters may be missing, because converters sometimes lose them.
 */
final class RunningTextRemover {
    private static final int MIN_LENGTH = 4;
    private static final int LONG_LINE = 15;
    private static final Pattern PAGE_MARKER = Pattern.compile("Page\\s*\\d{1,4}\\s*of\\s*\\d{1,4}");
    private static final Pattern HAS_CONTENT = Pattern.compile("[\\p{L}\\p{N}]");
    private static final Pattern LETTER = Pattern.compile("\\p{L}");

    private RunningTextRemover() {}

    static String remove(String markdown, Collection<String> runningLines) {
        Pattern pattern = combined(runningLines);
        StringBuilder out = new StringBuilder();
        for (String block : markdown.split("\n\n")) {
            String cleaned = block.startsWith("![") ? block : clean(block, pattern);
            if (!HAS_CONTENT.matcher(cleaned).find() && !block.startsWith("![")) continue;
            if (out.length() > 0) out.append("\n\n");
            out.append(cleaned);
        }
        return out.toString();
    }

    private static String clean(String block, Pattern pattern) {
        String withoutRunning = pattern.matcher(block).replaceAll(" ");
        String withoutMarkers = PAGE_MARKER.matcher(withoutRunning).replaceAll(" ");
        return withoutMarkers.replaceAll("[ \\t]{2,}", " ").replaceAll(" +([.,;:])", "$1").replaceAll("^(#+) +$", "").strip();
    }

    /** One pattern for all lines (longest first); digits match any number and spaces any amount of whitespace. */
    private static Pattern combined(Collection<String> lines) {
        List<String> sorted = lines.stream()
            .map(String::strip)
            .filter(line -> line.length() >= MIN_LENGTH && LETTER.matcher(line).find())
            .sorted(Comparator.comparingInt(String::length).reversed())
            .distinct()
            .toList();
        List<String> whole = sorted.stream().filter(line -> line.length() < LONG_LINE).map(RunningTextRemover::toRegex).distinct().toList();
        List<String> long_ = sorted.stream().filter(line -> line.length() >= LONG_LINE).map(RunningTextRemover::toRegex).distinct().toList();
        List<String> alternatives = new java.util.ArrayList<>();
        if (!long_.isEmpty()) alternatives.add("(?:" + String.join("|", long_) + ")");
        if (!whole.isEmpty()) alternatives.add("(?<![\\p{L}\\p{N}])(?:" + String.join("|", whole) + ")(?![\\p{L}\\p{N}])");
        if (alternatives.isEmpty()) return Pattern.compile("(?!)");
        return Pattern.compile(String.join("|", alternatives));
    }

    private static String toRegex(String line) {
        return java.util.Arrays.stream(line.split("\\s+"))
            .map(token -> {
                String pattern = java.util.Arrays.stream(TeiMarkdownConverter.escapeInline(token).split("(?<=\\d)(?=\\D)|(?<=\\D)(?=\\d)"))
                    .map(part -> part.matches("\\d+") ? "\\d+" : Pattern.quote(part))
                    .collect(Collectors.joining());
                return LETTER.matcher(token).find() ? pattern : "(?:" + pattern + ")?";
            })
            .collect(Collectors.joining("\\s*"));
    }
}
