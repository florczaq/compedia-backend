package org.compedia.articles.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeiMarkdownConverterTest {

    /** Numbered sections, abstract, figure with position, table, back matter and references. */
    private static final String NUMBERED = """
        <?xml version="1.0" encoding="UTF-8"?>
        <TEI xmlns="http://www.tei-c.org/ns/1.0">
          <teiHeader>
            <fileDesc><titleStmt><title level="a" type="main">Autophagy in colon cells</title></titleStmt></fileDesc>
            <profileDesc><abstract><div><p>We study *Slp* and cells.</p></div></abstract></profileDesc>
          </teiHeader>
          <text xml:lang="en">
            <body>
              <div><head n="1">Introduction</head>
                <p>Cancer is common <ref type="bibr" target="#b0">[1]</ref>, <ref type="bibr" target="#b1">2</ref> and the
                   level is 5 mg mL<hi rend="superscript">-1</hi> in H<hi rend="subscript">2</hi>O. See <ref type="figure" target="#fig_0">Fig. 1</ref>.</p>
              </div>
              <div><head n="2">Methods</head>
                <p>Cells were grown.</p>
                <div><head n="2.1">Cell culture</head><p>Plain text with snake_case.</p></div>
              </div>
              <figure xml:id="fig_0" coords="5,56.0,70.0,480.0,300.0"><head>Fig. 1.</head><label>1</label>
                <figDesc>Slp reduces viability.</figDesc></figure>
              <figure type="table" xml:id="tab_0" coords="6,56.0,70.0,480.0,100.0"><head>Table 1</head>
                <figDesc>Doses.</figDesc>
                <table><row><cell>Dose</cell><cell>Cells</cell></row><row><cell>25</cell><cell>0.8</cell></row></table></figure>
            </body>
            <back>
              <div type="acknowledgement"><div><p>Thanks to all.</p></div></div>
              <div type="references"><listBibl>
                <biblStruct xml:id="b0"><analytic><title level="a" type="main">A study of cells</title>
                  <author><persName><forename type="first">Anna</forename><surname>Smith</surname></persName></author>
                  <author><persName><forename type="first">Bo</forename><surname>Li</surname></persName></author></analytic>
                  <monogr><title level="j">Food Funct.</title><imprint><biblScope unit="volume">10</biblScope>
                  <biblScope unit="page" from="1767" to="1780"/><date type="published" when="2019-02-19"/></imprint></monogr>
                  <idno type="DOI">10.1039/c9fo90006c</idno></biblStruct>
              </listBibl></div>
            </back>
          </text>
        </TEI>
        """;

    /** No abstract, no section numbers, author-year citations, no references. */
    private static final String UNNUMBERED = """
        <TEI xmlns="http://www.tei-c.org/ns/1.0">
          <teiHeader><fileDesc><titleStmt><title>Plain paper</title></titleStmt></fileDesc></teiHeader>
          <text><body>
            <div><head>Background</head>
              <p>As shown by <ref type="bibr">Smith et al., 2019</ref> this works.</p>
              <div><head>Earlier work</head><p>More text.</p>
                <div><head>Details</head><p># not a heading</p></div>
              </div>
            </div>
            <div><p>A section without any heading.</p></div>
          </body></text>
        </TEI>
        """;

    private static TeiMarkdownConverter.Result convert(String tei, List<TeiMarkdownConverter.Figure> seen) {
        return TeiMarkdownConverter.convert(tei, figure -> {
            seen.add(figure);
            return figure.table() ? "" : "![Figure " + figure.label() + "](image-id)";
        });
    }

    @DisplayName("Should take the title and write the abstract and numbered sections with the right heading levels")
    @Test
    void convertsNumberedSections() {
        var result = convert(NUMBERED, new ArrayList<>());

        assertEquals("Autophagy in colon cells", result.title());
        String md = result.markdown();
        assertTrue(md.startsWith("## Abstract\n\nWe study \\*Slp\\* and cells."), md);
        assertTrue(md.contains("\n\n## Introduction\n\n"), md);
        assertTrue(md.contains("\n\n## Methods\n\n"), md);
        assertTrue(md.contains("\n\n### Cell culture\n\nPlain text with snake\\_case."), md);
    }

    @DisplayName("Should format citations, superscripts and subscripts")
    @Test
    void formatsInlineElements() {
        String md = convert(NUMBERED, new ArrayList<>()).markdown();

        assertTrue(md.contains("Cancer is common \\[1\\], \\[2\\] and"), md);
        assertTrue(md.contains("5 mg mL⁻¹ in H₂O."), md);
        assertTrue(md.contains("See Fig. 1."), md);
    }

    @DisplayName("Should hand each figure with its page to the renderer and put its result before the caption")
    @Test
    void placesFiguresWithCaptions() {
        List<TeiMarkdownConverter.Figure> seen = new ArrayList<>();
        String md = convert(NUMBERED, seen).markdown();

        assertEquals(2, seen.size());
        assertEquals(5, seen.get(0).page());
        assertEquals("1", seen.get(0).label());
        assertFalse(seen.get(0).table());
        assertTrue(seen.get(1).table());
        assertTrue(md.contains("![Figure 1](image-id)\n\n**Fig. 1.** Slp reduces viability."), md);
    }

    @DisplayName("Should write a table as a markdown table with its caption")
    @Test
    void convertsTables() {
        String md = convert(NUMBERED, new ArrayList<>()).markdown();

        assertTrue(md.contains("| Dose | Cells |\n| --- | --- |\n| 25 | 0.8 |"), md);
        assertTrue(md.contains("**Table 1** Doses."), md);
    }

    @DisplayName("Should keep the back matter and write the references as a numbered list")
    @Test
    void convertsBackMatterAndReferences() {
        String md = convert(NUMBERED, new ArrayList<>()).markdown();

        assertTrue(md.contains("## Acknowledgements\n\nThanks to all."), md);
        assertTrue(md.contains("## References\n\n1. Anna Smith, Bo Li. A study of cells. *Food Funct.*, 2019, 10, 1767-1780. doi:10.1039/c9fo90006c"), md);
    }

    @DisplayName("Should work without an abstract, section numbers or references, using the nesting depth for levels")
    @Test
    void convertsDocumentWithoutNumbering() {
        String md = convert(UNNUMBERED, new ArrayList<>()).markdown();

        assertFalse(md.contains("Abstract"), md);
        assertFalse(md.contains("References"), md);
        assertTrue(md.contains("## Background"), md);
        assertTrue(md.contains("### Earlier work"), md);
        assertTrue(md.contains("#### Details"), md);
        assertTrue(md.contains("A section without any heading."), md);
    }

    @DisplayName("Should keep author-year citations as text and protect a paragraph that starts like a heading")
    @Test
    void keepsAuthorYearCitationsAndEscapesBlockStarts() {
        String md = convert(UNNUMBERED, new ArrayList<>()).markdown();

        assertTrue(md.contains("As shown by Smith et al., 2019 this works."), md);
        assertTrue(md.contains("\\# not a heading"), md);
    }

    @DisplayName("Should derive the heading level from the section number or the depth")
    @Test
    void headingLevels() {
        assertEquals(2, TeiMarkdownConverter.headingLevel("1", 1));
        assertEquals(3, TeiMarkdownConverter.headingLevel("2.1", 1));
        assertEquals(4, TeiMarkdownConverter.headingLevel("3.2.1.", 1));
        assertEquals(2, TeiMarkdownConverter.headingLevel("", 0));
        assertEquals(3, TeiMarkdownConverter.headingLevel(null, 2));
        assertEquals(6, TeiMarkdownConverter.headingLevel("1.2.3.4.5.6.7", 1));
    }

    @DisplayName("Should read the page from the coordinates GROBID adds to a figure")
    @Test
    void readsPageFromCoordinates() {
        assertEquals(5, TeiMarkdownConverter.page("5,56.0,70.0,480.0,300.0"));
        assertEquals(12, TeiMarkdownConverter.page("12,1,2,3,4;13,1,2,3,4"));
        assertEquals(0, TeiMarkdownConverter.page(""));
        assertEquals(0, TeiMarkdownConverter.page(null));
    }

    @DisplayName("Should list the figures in reading order with their label, caption and page")
    @Test
    void listsFigures() {
        var figures = TeiMarkdownConverter.figures(NUMBERED);

        assertEquals(2, figures.size());
        assertEquals("1", figures.get(0).label());
        assertEquals("**Fig. 1.** Slp reduces viability.", figures.get(0).caption());
        assertEquals(5, figures.get(0).page());
        assertTrue(figures.get(1).table());
    }

    @DisplayName("Should not repeat the label when the description already starts with it, and give a graphic no caption")
    @Test
    void buildsCaptions() {
        String tei = """
            <TEI xmlns="http://www.tei-c.org/ns/1.0"><text><body>
              <figure coords="3,1,2,3,4"><head>Fig. 2 .</head><label>2</label><figDesc>Fig. 2. Cells at rest.</figDesc></figure>
              <figure coords="9,1,2,3,4"><head>Fig. 2</head><label>2</label></figure>
            </body></text></TEI>
            """;
        var figures = TeiMarkdownConverter.figures(tei);

        assertEquals("Fig. 2. Cells at rest.", figures.get(0).caption());
        assertEquals("", figures.get(1).caption());
        assertEquals(9, figures.get(1).page());
    }

    @DisplayName("Should only use superscript and subscript forms when every character has one")
    @Test
    void scripts() {
        assertEquals("²⁴", TeiMarkdownConverter.Scripts.superscript("24"));
        assertEquals("₂", TeiMarkdownConverter.Scripts.subscript("2"));
        assertNull(TeiMarkdownConverter.Scripts.superscript("Q"));
        assertNull(TeiMarkdownConverter.Scripts.subscript(""));
    }
}
