package org.compedia.articles.services;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the TEI XML that GROBID produces for a scientific article into markdown: the abstract, the sections with
 * headings of the right level, paragraphs, figures and tables, the back matter and the reference list.
 * Everything is optional (an article may have no abstract, no numbered sections or no references), and heading
 * levels come from the section numbering when there is one and from the nesting depth otherwise.
 */
final class TeiMarkdownConverter {

    /** A figure or table found in the text. {@code page} is 1-based, or 0 if GROBID gave no position. */
    record Figure(String label, String caption, int page, boolean table) {}

    /** Decides what is shown in the place of a figure (usually the image links); returns "" if nothing. */
    interface FigureRenderer {
        String render(Figure figure);
    }

    record Result(String title, String markdown) {}

    private static final int MAX_HEADING_LEVEL = 6;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern FIRST_NUMBER = Pattern.compile("^\\s*(\\d+)");
    private static final Pattern BRACKETED_NUMBER = Pattern.compile("^[\\[(]?\\s*(\\d+(?:\\s*[,\\u2013\\u2014-]\\s*\\d+)*)\\s*[])]?$");

    private final FigureRenderer figureRenderer;
    private final List<String> blocks = new ArrayList<>();

    private TeiMarkdownConverter(FigureRenderer figureRenderer) {
        this.figureRenderer = figureRenderer;
    }

    static Result convert(String tei, FigureRenderer figureRenderer) {
        Document document = Jsoup.parse(tei, "", Parser.xmlParser());
        TeiMarkdownConverter converter = new TeiMarkdownConverter(figureRenderer);

        Element titleElement = document.selectFirst("teiHeader fileDesc titleStmt title");
        String title = titleElement == null ? "" : normalize(titleElement.text());

        converter.addAbstract(document.selectFirst("teiHeader profileDesc abstract"));
        Element body = document.selectFirst("text > body");
        if (body != null) converter.addChildren(body, 0);
        Element back = document.selectFirst("text > back");
        if (back != null) converter.addBack(back);

        return new Result(title, String.join("\n\n", converter.blocks).strip());
    }

    /** All figures and tables of the document in reading order. */
    static List<Figure> figures(String tei) {
        Document document = Jsoup.parse(tei, "", Parser.xmlParser());
        return document.select("figure").stream().map(TeiMarkdownConverter::figureOf).toList();
    }

    // ---- sections -----------------------------------------------------------------------------

    private void addAbstract(Element abstractElement) {
        if (abstractElement == null) return;
        List<String> paragraphs = new ArrayList<>();
        for (Element p : abstractElement.select("p")) {
            String text = inline(p);
            if (!text.isBlank()) paragraphs.add(blockStart(text));
        }
        if (paragraphs.isEmpty()) return;
        blocks.add("## Abstract");
        blocks.addAll(paragraphs);
    }

    /** Renders the children of a body or section element in document order. */
    private void addChildren(Element parent, int depth) {
        for (Element child : parent.children()) {
            switch (child.normalName()) {
                case "div" -> addChildren(child, depth + 1);
                case "head" -> addHeading(child, depth);
                case "p" -> addParagraph(child);
                case "figure" -> addFigure(child);
                case "formula" -> addParagraph(child);
                case "note" -> addParagraph(child);
                case "list" -> addList(child);
                default -> { /* anchors, empty markers and the like */ }
            }
        }
    }

    private void addBack(Element back) {
        for (Element section : back.children()) {
            if (!section.normalName().equals("div")) continue;
            if ("references".equals(section.attr("type")) || section.selectFirst("listBibl") != null) {
                addReferences(section);
                continue;
            }
            if (children(section, "head").isEmpty()) {
                String heading = headingFromType(section.attr("type"));
                if (!heading.isEmpty()) blocks.add("## " + heading);
            }
            addChildren(section, 0);
        }
    }

    private void addHeading(Element head, int depth) {
        String text = inline(head);
        if (text.isBlank()) return;
        int level = headingLevel(head.attr("n"), depth);
        blocks.add("#".repeat(level) + " " + text);
    }

    /**
     * "2" -> level 2, "2.1" -> level 3, and so on (level 1 is the article title, which is not part of the content).
     * Without a section number the nesting depth is used.
     */
    static int headingLevel(String number, int depth) {
        int level;
        String n = number == null ? "" : number.strip();
        if (!n.isEmpty() && n.matches("[0-9A-Za-z]+(\\.[0-9A-Za-z]+)*\\.?")) {
            level = n.replaceAll("\\.$", "").split("\\.").length + 1;
        } else {
            level = Math.max(depth, 1) + 1;
        }
        return Math.min(level, MAX_HEADING_LEVEL);
    }

    private static String headingFromType(String type) {
        if (type == null || type.isBlank()) return "";
        return switch (type.toLowerCase()) {
            case "acknowledgement", "acknowledgements", "acknowledgment", "acknowledgments" -> "Acknowledgements";
            case "annex" -> "Appendix";
            case "funding" -> "Funding";
            case "availability" -> "Availability";
            case "conflict", "competinginterests" -> "Conflicts of interest";
            default -> Character.toUpperCase(type.charAt(0)) + type.substring(1);
        };
    }

    // ---- paragraphs, lists ----------------------------------------------------------------------

    private void addParagraph(Element p) {
        String text = inline(p);
        if (!text.isBlank()) blocks.add(blockStart(text));
    }

    private void addList(Element list) {
        List<String> items = new ArrayList<>();
        for (Element item : list.select("item")) {
            String text = inline(item);
            if (!text.isBlank()) items.add("- " + text);
        }
        if (!items.isEmpty()) blocks.add(String.join("\n", items));
    }

    // ---- figures and tables -----------------------------------------------------------------------

    private static final Pattern CAPTION_START = Pattern.compile("^(Fig(ure)?s?\\.?|Table|Scheme)\\s*[A-Za-z]?\\d+", Pattern.CASE_INSENSITIVE);

    /**
     * The caption is the description, preceded by the head ("Fig. 1.") unless the description already starts with it.
     * A figure without a description (only a graphic that GROBID located on a page) has no caption.
     */
    private static Figure figureOf(Element figure) {
        boolean table = "table".equals(figure.attr("type"));
        String head = figure.selectFirst("head") == null ? "" : inline(figure.selectFirst("head"));
        String label = figure.selectFirst("label") == null ? "" : normalize(figure.selectFirst("label").text());
        String description = figure.selectFirst("figDesc") == null ? "" : inline(figure.selectFirst("figDesc"));
        String caption = "";
        if (!description.isBlank()) {
            caption = CAPTION_START.matcher(description).find() || head.isBlank()
                ? description : "**" + head.replaceAll("\\s+([.:])", "$1") + "** " + description;
        }
        return new Figure(label, caption.strip(), page(figure.attr("coords")), table);
    }

    private void addFigure(Element element) {
        Figure figure = figureOf(element);
        String rendered = figureRenderer.render(figure);
        if (rendered != null && !rendered.isBlank()) blocks.add(rendered.strip());
        if (figure.table()) {
            String markdownTable = markdownTable(element.selectFirst("table"));
            if (!markdownTable.isEmpty()) blocks.add(markdownTable);
        }
        if (!figure.caption().isBlank()) blocks.add(figure.caption());
    }

    /** GROBID writes the position as "page,x,y,width,height" (several boxes are separated by ';'). */
    static int page(String coords) {
        if (coords == null) return 0;
        Matcher matcher = FIRST_NUMBER.matcher(coords);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private String markdownTable(Element table) {
        if (table == null) return "";
        List<List<String>> rows = new ArrayList<>();
        for (Element row : table.select("row")) {
            List<String> cells = new ArrayList<>();
            for (Element cell : row.select("cell")) {
                cells.add(inline(cell).replace("|", "\\|"));
            }
            if (!cells.isEmpty()) rows.add(cells);
        }
        if (rows.isEmpty()) return "";
        int columns = rows.stream().mapToInt(List::size).max().orElse(1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            List<String> cells = new ArrayList<>(rows.get(i));
            while (cells.size() < columns) cells.add("");
            out.append("| ").append(String.join(" | ", cells)).append(" |\n");
            if (i == 0) out.append("|").append(" --- |".repeat(columns)).append("\n");
        }
        return out.toString().strip();
    }

    // ---- references -------------------------------------------------------------------------------

    private void addReferences(Element section) {
        List<String> entries = new ArrayList<>();
        int number = 1;
        for (Element bibl : section.select("biblStruct")) {
            String entry = formatReference(bibl);
            if (!entry.isBlank()) entries.add(number++ + ". " + entry);
        }
        if (entries.isEmpty()) return;
        blocks.add("## References");
        blocks.add(String.join("\n", entries));
    }

    private String formatReference(Element bibl) {
        List<String> authors = new ArrayList<>();
        Element source = bibl.selectFirst("analytic") != null ? bibl.selectFirst("analytic") : bibl.selectFirst("monogr");
        if (source != null) {
            for (Element author : children(source, "author")) {
                String forenames = String.join(" ", author.select("persName forename").eachText());
                String surname = author.selectFirst("persName surname") == null ? "" : author.selectFirst("persName surname").text();
                String name = normalize(forenames + " " + surname);
                if (!name.isBlank()) authors.add(name);
            }
        }
        Element analyticTitle = bibl.selectFirst("analytic title");
        Element monogrTitle = bibl.selectFirst("monogr title");
        String title = analyticTitle != null ? normalize(analyticTitle.text()) : "";
        String venue = monogrTitle != null ? normalize(monogrTitle.text()) : "";
        if (title.isEmpty()) {
            title = venue;
            venue = "";
        }

        Element date = bibl.selectFirst("monogr imprint date");
        String year = date == null ? "" : normalize(date.hasAttr("when") ? date.attr("when") : date.text());
        if (year.length() > 4) year = year.substring(0, 4);
        Element volume = bibl.selectFirst("monogr imprint biblScope[unit=volume]");
        Element pages = bibl.selectFirst("monogr imprint biblScope[unit=page]");
        String pageRange = pages == null ? "" : pages.hasAttr("from")
            ? pages.attr("from") + (pages.hasAttr("to") && !pages.attr("to").equals(pages.attr("from")) ? "-" + pages.attr("to") : "")
            : normalize(pages.text());
        Element doi = bibl.selectFirst("idno[type=DOI]");

        List<String> parts = new ArrayList<>();
        if (!authors.isEmpty()) parts.add(escapeInline(String.join(", ", authors)));
        if (!title.isEmpty()) parts.add(escapeInline(title));
        List<String> source2 = new ArrayList<>();
        if (!venue.isEmpty()) source2.add("*" + escapeInline(venue) + "*");
        if (!year.isEmpty()) source2.add(year);
        if (volume != null && !volume.text().isBlank()) source2.add(escapeInline(normalize(volume.text())));
        if (!pageRange.isEmpty()) source2.add(escapeInline(pageRange));
        if (!source2.isEmpty()) parts.add(String.join(", ", source2));
        String entry = String.join(". ", parts);
        if (doi != null && !doi.text().isBlank()) entry += ". doi:" + escapeInline(normalize(doi.text()));
        return entry;
    }

    // ---- inline text ------------------------------------------------------------------------------

    /** The text of an element with markdown characters escaped and citations, emphasis and indices formatted. */
    private static String inline(Element element) {
        StringBuilder out = new StringBuilder();
        appendInline(element, out);
        return normalize(out.toString());
    }

    private static void appendInline(Node parent, StringBuilder out) {
        for (Node node : parent.childNodes()) {
            if (node instanceof TextNode text) {
                out.append(escapeInline(text.getWholeText()));
            } else if (node instanceof Element element) {
                switch (element.normalName()) {
                    case "ref" -> out.append(reference(element));
                    case "hi" -> out.append(highlighted(element));
                    case "note" -> { /* footnotes are added as paragraphs of their own */ }
                    case "lb" -> out.append(' ');
                    default -> appendInline(element, out);
                }
            }
        }
    }

    private static String reference(Element ref) {
        String text = normalize(ref.text());
        if ("bibr".equals(ref.attr("type"))) {
            Matcher numeric = BRACKETED_NUMBER.matcher(text);
            if (numeric.matches()) return "\\[" + numeric.group(1) + "\\]";
        }
        StringBuilder out = new StringBuilder();
        appendInline(ref, out);
        return out.toString();
    }

    private static String highlighted(Element hi) {
        StringBuilder inner = new StringBuilder();
        appendInline(hi, inner);
        String text = inner.toString();
        if (text.isBlank()) return text;
        String rend = hi.attr("rend").toLowerCase();
        if (rend.contains("superscript")) {
            String mapped = Scripts.superscript(hi.text());
            return mapped != null ? mapped : text;
        }
        if (rend.contains("subscript")) {
            String mapped = Scripts.subscript(hi.text());
            return mapped != null ? mapped : text;
        }
        String trimmed = text.strip();
        String before = text.substring(0, text.indexOf(trimmed));
        String after = text.substring(before.length() + trimmed.length());
        if (rend.contains("bold")) return before + "**" + trimmed + "**" + after;
        if (rend.contains("italic")) return before + "*" + trimmed + "*" + after;
        return text;
    }

    static String escapeInline(String text) {
        return text.replaceAll("([\\\\*_\\[\\]])", "\\\\$1");
    }

    /** Protects a paragraph that starts like a heading, quote or list item. */
    static String blockStart(String text) {
        if (text.startsWith("#") || text.startsWith(">") || text.startsWith("- ") || text.startsWith("+ ")) {
            return "\\" + text;
        }
        return text.replaceFirst("^(\\d+)([.)])(\\s)", "$1\\\\$2$3");
    }

    private static List<Element> children(Element parent, String name) {
        return parent.children().stream().filter(child -> child.normalName().equals(name)).toList();
    }

    private static String normalize(String text) {
        return WHITESPACE.matcher(text).replaceAll(" ").strip();
    }

    /** Unicode superscript and subscript forms, for text that has all its characters in them. */
    static final class Scripts {
        private static final Map<Character, Character> SUPER = Map.ofEntries(
            Map.entry('0', '⁰'), Map.entry('1', '¹'), Map.entry('2', '²'), Map.entry('3', '³'),
            Map.entry('4', '⁴'), Map.entry('5', '⁵'), Map.entry('6', '⁶'), Map.entry('7', '⁷'),
            Map.entry('8', '⁸'), Map.entry('9', '⁹'), Map.entry('+', '⁺'), Map.entry('-', '⁻'),
            Map.entry('=', '⁼'), Map.entry('(', '⁽'), Map.entry(')', '⁾'), Map.entry('n', 'ⁿ'),
            Map.entry('i', 'ⁱ'), Map.entry('a', 'ᵃ'), Map.entry('b', 'ᵇ'), Map.entry('c', 'ᶜ'),
            Map.entry('d', 'ᵈ'), Map.entry('e', 'ᵉ'), Map.entry('f', 'ᶠ'), Map.entry('g', 'ᵍ'),
            Map.entry('h', 'ʰ'), Map.entry('j', 'ʲ'), Map.entry('k', 'ᵏ'), Map.entry('l', 'ˡ'),
            Map.entry('m', 'ᵐ'), Map.entry('o', 'ᵒ'), Map.entry('p', 'ᵖ'), Map.entry('r', 'ʳ'),
            Map.entry('s', 'ˢ'), Map.entry('t', 'ᵗ'), Map.entry('u', 'ᵘ'), Map.entry('v', 'ᵛ'),
            Map.entry('w', 'ʷ'), Map.entry('x', 'ˣ'), Map.entry('y', 'ʸ'), Map.entry('z', 'ᶻ'));
        private static final Map<Character, Character> SUB = Map.ofEntries(
            Map.entry('0', '₀'), Map.entry('1', '₁'), Map.entry('2', '₂'), Map.entry('3', '₃'),
            Map.entry('4', '₄'), Map.entry('5', '₅'), Map.entry('6', '₆'), Map.entry('7', '₇'),
            Map.entry('8', '₈'), Map.entry('9', '₉'), Map.entry('+', '₊'), Map.entry('-', '₋'),
            Map.entry('=', '₌'), Map.entry('(', '₍'), Map.entry(')', '₎'), Map.entry('a', 'ₐ'),
            Map.entry('e', 'ₑ'), Map.entry('h', 'ₕ'), Map.entry('i', 'ᵢ'), Map.entry('j', 'ⱼ'),
            Map.entry('k', 'ₖ'), Map.entry('l', 'ₗ'), Map.entry('m', 'ₘ'), Map.entry('n', 'ₙ'),
            Map.entry('o', 'ₒ'), Map.entry('p', 'ₚ'), Map.entry('r', 'ᵣ'), Map.entry('s', 'ₛ'),
            Map.entry('t', 'ₜ'), Map.entry('u', 'ᵤ'), Map.entry('v', 'ᵥ'), Map.entry('x', 'ₓ'));

        /** The superscript form of the text, or null if some character has none. */
        static String superscript(String text) {
            return map(text, SUPER);
        }

        static String subscript(String text) {
            return map(text, SUB);
        }

        private static String map(String text, Map<Character, Character> table) {
            String trimmed = text.strip();
            if (trimmed.isEmpty()) return null;
            StringBuilder out = new StringBuilder();
            for (char c : trimmed.toCharArray()) {
                if (c == ',' || c == ' ' || c == '–') {   // separators of citation lists stay as they are
                    out.append(c);
                    continue;
                }
                Character mapped = table.get(c);
                if (mapped == null) return null;
                out.append(mapped);
            }
            return out.toString();
        }
    }
}
