package org.compedia.articles.services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decides which extracted images belong to which figure of an article. In many PDFs the caption of a figure and its
 * picture are on different pages, so images are matched by figure number and not by page:
 * <ol>
 *   <li>The figures found on a page (with or without caption text) share the images of that page, under their
 *       figure numbers.</li>
 *   <li>A figure with a caption shows the images assigned to its number, right before the caption.</li>
 *   <li>Captions that still have no image take the last of the images that are left, in order (pictures come after
 *       the text and decoration such as logos comes before it).</li>
 *   <li>What remains is appended at the end of the article.</li>
 * </ol>
 */
final class FigureImageMatcher {
    private static final Pattern NUMBER = Pattern.compile("(\\d+)");
    private static final Pattern CAPTION_NUMBER = Pattern.compile("^[*\\s]*(?:Fig(?:ure)?s?\\.?|Scheme)\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

    private final Map<String, List<ExtractedImage>> byFigure = new HashMap<>();
    private final Set<String> captionedFigures = new HashSet<>();
    private final List<ExtractedImage> unmatched = new ArrayList<>();

    FigureImageMatcher(Map<Integer, List<ExtractedImage>> imagesByPage, List<TeiMarkdownConverter.Figure> figures) {
        Map<Integer, List<ExtractedImage>> pending = new TreeMap<>();
        Map<String, Integer> pageOf = new HashMap<>();
        imagesByPage.forEach((pageIndex, images) -> {
            pending.put(pageIndex + 1, new ArrayList<>(images));
            images.forEach(image -> pageOf.put(image.id(), pageIndex + 1));
        });

        List<TeiMarkdownConverter.Figure> captioned = new ArrayList<>();
        Map<Integer, List<TeiMarkdownConverter.Figure>> graphicsByPage = new TreeMap<>();
        for (TeiMarkdownConverter.Figure figure : figures) {
            if (figure.table()) continue;
            if (!figure.caption().isBlank()) {
                captioned.add(figure);
                captionedFigures.add(key(figure));
            }
            if (figure.page() > 0) {
                graphicsByPage.computeIfAbsent(figure.page(), page -> new ArrayList<>()).add(figure);
            }
        }

        graphicsByPage.forEach((page, graphics) -> {
            List<ExtractedImage> images = pending.getOrDefault(page, new ArrayList<>());
            for (int i = 0; i < graphics.size() && !images.isEmpty(); i++) {
                int take = (int) Math.ceil((double) images.size() / (graphics.size() - i));
                List<ExtractedImage> chunk = new ArrayList<>(images.subList(0, take));
                images.subList(0, take).clear();
                byFigure.computeIfAbsent(key(graphics.get(i)), k -> new ArrayList<>()).addAll(chunk);
            }
        });

        List<ExtractedImage> leftover = new ArrayList<>();
        pending.values().forEach(leftover::addAll);

        List<String> missing = captioned.stream().map(FigureImageMatcher::key)
            .filter(figureKey -> !byFigure.containsKey(figureKey)).distinct().toList();
        Map<Integer, Integer> anchors = anchorPages(pageOf);
        if (!missing.isEmpty() && !anchors.isEmpty()) {
            assignBetweenAnchors(missing, anchors, leftover, pageOf);
        } else if (!missing.isEmpty() && leftover.size() >= missing.size()) {
            int firstTaken = leftover.size() - missing.size();
            for (int i = 0; i < missing.size(); i++) {
                byFigure.computeIfAbsent(missing.get(i), k -> new ArrayList<>()).add(leftover.get(firstTaken + i));
            }
            leftover = new ArrayList<>(leftover.subList(0, firstTaken));
        }
        unmatched.addAll(leftover);
    }

    private Map<Integer, Integer> anchorPages(Map<String, Integer> pageOf) {
        Map<Integer, Integer> anchors = new TreeMap<>();
        byFigure.forEach((figureKey, images) -> {
            Matcher number = NUMBER.matcher(figureKey);
            if (figureKey.startsWith("figure ") && number.find() && !images.isEmpty()) {
                anchors.put(Integer.parseInt(number.group(1)), pageOf.get(images.get(0).id()));
            }
        });
        return anchors;
    }

    private void assignBetweenAnchors(List<String> missing, Map<Integer, Integer> anchors,
                                      List<ExtractedImage> leftover, Map<String, Integer> pageOf) {
        TreeMap<Integer, Integer> byNumber = new TreeMap<>(anchors);
        List<String> ascending = missing.stream()
            .filter(figureKey -> figureKey.startsWith("figure "))
            .sorted(java.util.Comparator.comparingInt(figureKey -> Integer.parseInt(figureKey.substring("figure ".length()))))
            .toList();
        int lastPage = 0;
        for (String figureKey : ascending) {
            int number = Integer.parseInt(figureKey.substring("figure ".length()));
            var before = byNumber.lowerEntry(number);
            var after = byNumber.higherEntry(number);
            int lower = Math.max(lastPage, before == null ? 0 : before.getValue());
            int upper = after == null ? Integer.MAX_VALUE : after.getValue();
            for (ExtractedImage candidate : leftover) {
                int page = pageOf.get(candidate.id());
                if (page > lower && page < upper) {
                    byFigure.computeIfAbsent(figureKey, k -> new ArrayList<>()).add(candidate);
                    leftover.remove(candidate);
                    lastPage = page;
                    break;
                }
            }
        }
    }

    /** The markdown to show for a figure at its place in the text ("" if its images are shown elsewhere). */
    String render(TeiMarkdownConverter.Figure figure) {
        if (figure.table()) return "";
        String key = key(figure);
        boolean hasCaption = !figure.caption().isBlank();
        if (!hasCaption && captionedFigures.contains(key)) return "";
        List<ExtractedImage> images = byFigure.remove(key);
        if (images == null) return "";
        return links(images, number(figure));
    }

    /** Images no figure claimed, in the order they appear in the PDF. */
    String renderUnplaced() {
        List<ExtractedImage> rest = new ArrayList<>();
        byFigure.values().forEach(rest::addAll);
        byFigure.clear();
        rest.addAll(unmatched);
        unmatched.clear();
        List<String> out = new ArrayList<>();
        for (ExtractedImage image : rest) {
            out.add("![" + image.name().replaceFirst("^Figure", "Image") + "](" + image.id() + ")");
        }
        return String.join("\n\n", out);
    }

    private static String links(List<ExtractedImage> images, String number) {
        List<String> out = new ArrayList<>();
        for (ExtractedImage image : images) {
            out.add("![" + (number == null ? image.name().replaceFirst("^Figure", "Image") : "Figure " + number) + "](" + image.id() + ")");
        }
        return String.join("\n\n", out);
    }

    private static String number(TeiMarkdownConverter.Figure figure) {
        Matcher fromLabel = NUMBER.matcher(figure.label());
        if (fromLabel.find()) return fromLabel.group(1);
        Matcher fromCaption = CAPTION_NUMBER.matcher(figure.caption());
        return fromCaption.find() ? fromCaption.group(1) : null;
    }

    private static String key(TeiMarkdownConverter.Figure figure) {
        String number = number(figure);
        return number != null ? "figure " + number : "page " + figure.page();
    }
}
