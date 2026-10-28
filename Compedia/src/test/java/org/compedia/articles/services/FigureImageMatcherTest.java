package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FigureImageMatcherTest {

    private static ExtractedImage image(String id) {
        return new ExtractedImage(id, "Figure 0");
    }

    private static TeiMarkdownConverter.Figure captioned(String label, int page) {
        return new TeiMarkdownConverter.Figure(label, "**Fig. " + label + ".** text", page, false);
    }

    private static TeiMarkdownConverter.Figure graphic(String label, int page) {
        return new TeiMarkdownConverter.Figure(label, "", page, false);
    }

    @DisplayName("Should put the image of a figure before its caption when they are on different pages")
    @Test
    void matchesByFigureNumberWhenCaptionAndGraphicAreOnDifferentPages() {
        var figures = List.of(captioned("1", 2), captioned("2", 2), graphic("2", 10), graphic("1", 9));
        var matcher = new FigureImageMatcher(Map.of(8, List.of(image("a")), 9, List.of(image("b"))), figures);

        assertEquals("![Figure 1](a)", matcher.render(figures.get(0)));
        assertEquals("![Figure 2](b)", matcher.render(figures.get(1)));
        assertEquals("", matcher.render(figures.get(2)));
        assertEquals("", matcher.render(figures.get(3)));
        assertEquals("", matcher.renderUnplaced());
    }

    @DisplayName("Should give a figure the images of its own page when the caption is on that page")
    @Test
    void matchesByPageWhenTheCaptionIsOnTheImagePage() {
        var figures = List.of(captioned("1", 3), captioned("2", 5));
        var matcher = new FigureImageMatcher(Map.of(2, List.of(image("a")), 4, List.of(image("b"), image("c"))), figures);

        assertEquals("![Figure 1](a)", matcher.render(figures.get(0)));
        assertEquals("![Figure 2](b)\n\n![Figure 2](c)", matcher.render(figures.get(1)));
    }

    @DisplayName("Should share the images of a page between the figures on it, in order")
    @Test
    void sharesImagesOfAPage() {
        var figures = List.of(captioned("1", 1), captioned("2", 1));
        var images = List.of(image("a"), image("b"), image("c"), image("d"));
        var matcher = new FigureImageMatcher(Map.of(0, images), figures);

        assertEquals("![Figure 1](a)\n\n![Figure 1](b)", matcher.render(figures.get(0)));
        assertEquals("![Figure 2](c)\n\n![Figure 2](d)", matcher.render(figures.get(1)));
    }

    @DisplayName("Should give the last images to captions without a position and append the earlier ones at the end")
    @Test
    void alignsTrailingImagesWithCaptionsAndKeepsTheRest() {
        var figures = List.of(captioned("1", 2), captioned("2", 2));
        var images = Map.of(0, List.of(new ExtractedImage("logo", "Figure 1")),
            7, List.of(image("a")), 8, List.of(image("b")));
        var matcher = new FigureImageMatcher(images, figures);

        assertEquals("![Figure 1](a)", matcher.render(figures.get(0)));
        assertEquals("![Figure 2](b)", matcher.render(figures.get(1)));
        assertEquals("![Image 1](logo)", matcher.renderUnplaced());
    }

    @DisplayName("Should give a figure without a position the next image between the pages of its neighbours")
    @Test
    void usesFiguresWithKnownPagesAsAnchors() {
        var figures = List.of(captioned("1", 2), captioned("2", 2), captioned("3", 2), captioned("4", 2),
            graphic("1", 25), graphic("3", 27));
        var images = Map.of(
            0, List.of(new ExtractedImage("logo", "Figure 1")),
            24, List.of(image("p25")), 25, List.of(image("p26")), 26, List.of(image("p27")),
            27, List.of(image("p28")), 28, List.of(image("p29")));
        var matcher = new FigureImageMatcher(images, figures);

        assertEquals("![Figure 1](p25)", matcher.render(figures.get(0)));
        assertEquals("![Figure 2](p26)", matcher.render(figures.get(1)));
        assertEquals("![Figure 3](p27)", matcher.render(figures.get(2)));
        assertEquals("![Figure 4](p28)", matcher.render(figures.get(3)));
        assertEquals("![Image 1](logo)\n\n![Image 0](p29)", matcher.renderUnplaced());
    }

    @DisplayName("Should not take a figure number from digits inside a text that is no caption")
    @Test
    void ignoresDigitsInTextThatIsNotACaption() {
        var stray = new TeiMarkdownConverter.Figure("", "reported that L. casei X11 grows", 15, false);
        var figures = List.of(stray, captioned("1", 2), captioned("2", 2), graphic("1", 25), graphic("3", 27), captioned("3", 2));
        var images = Map.of(24, List.of(image("p25")), 25, List.of(image("p26")), 26, List.of(image("p27")));
        var matcher = new FigureImageMatcher(images, figures);

        assertEquals("![Figure 2](p26)", matcher.render(figures.get(2)));
        assertEquals("", matcher.render(stray));
    }

    @DisplayName("Should not guess when there are fewer images than captions")
    @Test
    void keepsImagesUnplacedWhenTheyAreFewerThanTheCaptions() {
        var figures = List.of(captioned("1", 2), captioned("2", 2), captioned("3", 2));
        var matcher = new FigureImageMatcher(Map.of(7, List.of(image("a"))), figures);

        assertEquals("", matcher.render(figures.get(0)));
        assertEquals("![Image 0](a)", matcher.renderUnplaced());
    }

    @DisplayName("Should show the images of a graphic whose caption is missing at the graphic")
    @Test
    void showsGraphicWithoutCaptionInPlace() {
        var figures = List.of(graphic("4", 6));
        var matcher = new FigureImageMatcher(Map.of(5, List.of(image("a"))), figures);

        assertEquals("![Figure 4](a)", matcher.render(figures.get(0)));
    }

    @DisplayName("Should never place images for tables")
    @Test
    void ignoresTables() {
        var table = new TeiMarkdownConverter.Figure("1", "Table 1", 2, true);
        var matcher = new FigureImageMatcher(Map.of(1, List.of(image("a"))), List.of(table));

        assertEquals("", matcher.render(table));
        assertEquals("![Image 0](a)", matcher.renderUnplaced());
    }
}
