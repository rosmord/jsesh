/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */
package jsesh.jsexport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

import jsesh.document.pictures.PictureRepository;
import jsesh.document.MDCDocument;
import jsesh.document.embeddedsigns.EmbeddedSignShapeRepository;
import jsesh.glyphs.fonts.CompositeHieroglyphShapeRepository;
import jsesh.io.document.MDCDocumentWriter;
import jsesh.io.document.DocumentHeaderCodec;
import jsesh.io.document.JSeshInfoReader;
import jsesh.io.document.MDCDocumentReader;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.parser.MDCParser;
import jsesh.parser.lexer.MdcLexer;
import jsesh.parser.lexer.MdcLexicon;
import jsesh.parser.lexer.symbols.MdcSymbol;
import jsesh.render.style.DocumentPreferencesStyleConverter;
import jsesh.render.style.JSeshStyle;

/// Writes golden fixtures for the JavaScript port of the parser and writer.
///
/// Usage: `ExportFixtures <outputDir> <corpusDir>`. Writes:
/// - `parser-cases.json`: for each snippet of [ParserCases], the lexer symbols,
///   the AST (with philology read as signs, and as groups), and the MdC written
///   back from the model;
/// - `corpus/<name>.json`: for each `.gly` file of the corpus, the document
///   preferences, the AST of the text and the MdC written back from the model;
/// - `layout-cases.json`: for each snippet, the view tree built by the layout
///   in several styles ([#LAYOUT_VARIANTS]), see [LayoutExporter];
/// - `layout/<name>.json`: the view tree of each corpus file, laid out with
///   its own document preferences;
/// - `embedded-signs.json`: a document with signs stored in its header
///   (`sign1`...), its source and its view tree in some styles.
public final class ExportFixtures {

    /// The styles used to lay out the snippets.
    private static final Map<String, JSeshStyle> LAYOUT_VARIANTS = new LinkedHashMap<>();

    /// The wrapping width of the "wrapped" variants, in layout units.
    private static final double WRAP_WIDTH = 150.0;

    static {
        JSeshStyle base = JSeshStyle.DEFAULT;
        LAYOUT_VARIANTS.put("default", base);
        LAYOUT_VARIANTS.put("rtl", base.copy().options(o -> o.textDirection(TextDirection.RIGHT_TO_LEFT)).build());
        LAYOUT_VARIANTS.put("columns",
                base.copy().options(o -> o.textOrientation(TextOrientation.VERTICAL)).build());
        LAYOUT_VARIANTS.put("columnsRtl", base.copy().options(o -> o.textOrientation(TextOrientation.VERTICAL)
                .textDirection(TextDirection.RIGHT_TO_LEFT)).build());
        // Retrograde writing: the content of the quadrats is mirrored, not their order.
        LAYOUT_VARIANTS.put("retrograde", base.copy().options(o -> o.retrograde(true)).build());
        LAYOUT_VARIANTS.put("retrogradeRtl", base.copy().options(o -> o.retrograde(true)
                .textDirection(TextDirection.RIGHT_TO_LEFT)).build());
        LAYOUT_VARIANTS.put("centered", base.copy().options(o -> o.smallSignCentered(true)).build());
        // Quadrats which are too large are scaled as a whole, in lines and in columns.
        LAYOUT_VARIANTS.put("uniformScaling", base.copy().options(o -> o.uniformQuadratScaling(true)).build());
        LAYOUT_VARIANTS.put("columnsUniformScaling", base.copy().options(o -> o
                .textOrientation(TextOrientation.VERTICAL).uniformQuadratScaling(true)).build());
        // The width of the quadrats is not limited in lines.
        LAYOUT_VARIANTS.put("noWidthLimit", base.copy().options(o -> o.honourMaxQuadratWidthInLines(false)).build());
        // Soft wrapping (the width is also used by the JavaScript tests).
        LAYOUT_VARIANTS.put("wrapped", base.copy().geometry(g -> g.wrapWidth(WRAP_WIDTH)).build());
        // Wrapping to the width of an editor: the alignment of the lines is ignored.
        LAYOUT_VARIANTS.put("wrappedIgnoringAlignment", base.copy().geometry(g -> g.wrapWidth(WRAP_WIDTH))
                .options(o -> o.ignoreLineAlignment(true)).build());
        // A page, with different left and right margins (also used by the JavaScript tests).
        LAYOUT_VARIANTS.put("paged", base.copy().geometry(g -> g
                .page(new jsesh.render.style.PageSpecification(200.0, 0.0, 10.0, 30.0, 8.0, 8.0))
                .leftMargin(10.0).topMargin(8.0)).build());
        // A page with a height: the text is cut into pages (also used by the JavaScript tests).
        LAYOUT_VARIANTS.put("paginated", base.copy().geometry(g -> g
                .page(new jsesh.render.style.PageSpecification(200.0, 120.0, 10.0, 30.0, 8.0, 8.0))
                .leftMargin(10.0).topMargin(8.0)).build());
        // Right-to-left text on a page starts at the right margin, in lines and in columns.
        LAYOUT_VARIANTS.put("paginatedRtl", LAYOUT_VARIANTS.get("paginated").copy()
                .options(o -> o.textDirection(TextDirection.RIGHT_TO_LEFT)).build());
        LAYOUT_VARIANTS.put("paginatedColumnsRtl", LAYOUT_VARIANTS.get("paginatedRtl").copy()
                .options(o -> o.textOrientation(TextOrientation.VERTICAL)).build());
    }

    public static void main(String[] args) throws IOException {
        Path outputDir = Path.of(args[0]);
        Path corpusDir = Path.of(args[1]);
        Files.createDirectories(outputDir.resolve("corpus"));

        List<Object> cases = new ArrayList<>();
        for (String mdc : ParserCases.CASES) {
            cases.add(exportCase(mdc));
        }
        Files.writeString(outputDir.resolve("parser-cases.json"), Json.toJson(cases), StandardCharsets.UTF_8);

        List<Object> layoutCases = new ArrayList<>();
        for (String mdc : ParserCases.CASES) {
            exportLayoutCase(mdc).ifPresent(layoutCases::add);
        }
        Files.writeString(outputDir.resolve("layout-cases.json"), Json.toJson(layoutCases), StandardCharsets.UTF_8);
        Files.createDirectories(outputDir.resolve("layout"));

        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(corpusDir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".gly")).sorted().toList()) {
                String name = file.getFileName().toString();
                names.add(name);
                Files.writeString(outputDir.resolve("corpus").resolve(name.replaceAll("\\.gly$", ".json")),
                        Json.toJson(exportCorpusFile(file)), StandardCharsets.UTF_8);
                Files.writeString(outputDir.resolve("layout").resolve(name.replaceAll("\\.gly$", ".json")),
                        Json.toJson(exportCorpusLayout(file)), StandardCharsets.UTF_8);
            }
        }
        Files.writeString(outputDir.resolve("corpus").resolve("index.json"), Json.toJson(names),
                StandardCharsets.UTF_8);
        Files.writeString(outputDir.resolve("embedded-signs.json"), Json.toJson(exportEmbeddedSigns()),
                StandardCharsets.UTF_8);
        Files.writeString(outputDir.resolve("pictures.json"), Json.toJson(exportPictures()),
                StandardCharsets.UTF_8);
        System.out.println("Exported " + cases.size() + " cases and " + names.size() + " corpus files to " + outputDir);
    }

    private static Map<String, Object> exportCase(String mdc) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("input", mdc);
        result.put("symbols", lex(mdc));
        putAst(result, "ast", mdc, true);
        putAst(result, "astPhilologyGrouping", mdc, false);
        try {
            HieroglyphicText text = new MDCParserModelGenerator().parse(mdc);
            result.put("written", new MdCModelWriter().toMdC(text));
        } catch (Exception e) {
            result.put("writtenError", String.valueOf(e.getMessage()));
        }
        return result;
    }

    private static Optional<Object> exportLayoutCase(String mdc) {
        HieroglyphicText text;
        try {
            text = new MDCParserModelGenerator().parse(mdc);
        } catch (Exception e) {
            return Optional.empty();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("input", mdc);
        Map<String, Object> variants = new LinkedHashMap<>();
        LAYOUT_VARIANTS.forEach((name, style) -> variants.put(name, new LayoutExporter(style).export(text)));
        result.put("variants", variants);
        return Optional.of(result);
    }

    private static Map<String, Object> exportCorpusLayout(Path file) throws IOException {
        MDCDocumentReader reader = new MDCDocumentReader();
        reader.failFast();
        MDCDocument document;
        try {
            document = reader.loadFile(file.toFile());
        } catch (Exception e) {
            return Map.of("error", String.valueOf(e.getMessage()));
        }
        JSeshStyle style = DocumentPreferencesStyleConverter.applyDocumentPreferences(
                document.getDocumentPreferences(), JSeshStyle.DEFAULT);
        return new LayoutExporter(style).export(document.getHieroglyphicText());
    }

    /// The text of the embedded signs fixture: plain signs, groups and
    /// ligatures using the ligature zones of the signs.
    private static final String EMBEDDED_SIGNS_TEXT = "sign1-A1:sign2-sign1*sign2-sign1&&A1-w&&&sign2-G17";

    /// Two user drawings, 1800 units high as in the user sign folder: a
    /// triangle and a narrow sign with a hole.
    private static final String[] EMBEDDED_SIGNS_SVG = {
            "<svg xmlns='http://www.w3.org/2000/svg' width='1600' height='1800'>"
                    + "<path d='M 0 1800 L 800 0 L 1600 1800 Z'/></svg>",
            "<svg xmlns='http://www.w3.org/2000/svg' width='500' height='1200'>"
                    + "<path d='M 0 0 L 500 0 L 500 1200 L 0 1200 Z M 100 100 L 100 1100 L 400 1100 L 400 100 Z'/>"
                    + "</svg>" };

    /// A document with embedded signs, laid out by Java with the signs of its
    /// header in front of the standard fonts.
    private static Map<String, Object> exportEmbeddedSigns() throws IOException {
        MDCDocument document = new MDCDocument();
        for (String svg : EMBEDDED_SIGNS_SVG) {
            document.getEmbeddedSigns().add(svg.getBytes(StandardCharsets.UTF_8), "A1", "Fixture sign");
        }
        try {
            document.setHieroglyphicText(new MDCParserModelGenerator().parse(EMBEDDED_SIGNS_TEXT));
        } catch (Exception e) {
            throw new IOException(e);
        }
        String source = new MDCDocumentWriter().toMdC(document);

        CompositeHieroglyphShapeRepository fonts = new CompositeHieroglyphShapeRepository();
        fonts.addRepository(new EmbeddedSignShapeRepository(document.getEmbeddedSigns()));
        fonts.addRepository(LayoutExporter.standardFonts());
        JSeshStyle style = DocumentPreferencesStyleConverter.applyDocumentPreferences(
                document.getDocumentPreferences(), JSeshStyle.DEFAULT);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", source);
        Map<String, Object> variants = new LinkedHashMap<>();
        for (String name : List.of("default", "columnsRtl", "retrograde")) {
            JSeshStyle variant = name.equals("default") ? style : LAYOUT_VARIANTS.get(name);
            variants.put(name, new LayoutExporter(variant, fonts).export(document.getHieroglyphicText()));
        }
        result.put("variants", variants);
        return result;
    }

    /// The text of the pictures fixture: a free zone with pictures behind
    /// zones, a picture in a line, and a missing picture.
    private static final String PICTURES_TEXT = "%zone[layout=free,frame](%zone[x=150,y=300](i-w-!-A1)"
            + "-%picture[ref=pic1,x=0,y=0,width=2000]-%zone[x=900,y=100,layout=columns](ra:Z1)"
            + "-%picture[ref=pic2,x=1200,y=600])-!-A1-%picture[ref=pic2,height=200]-%picture[ref=pic1]-%picture[ref=pic9]";

    /// Two pictures: one with a size in pixels, one with a viewBox only.
    private static final String[] PICTURES_SVG = {
            "<svg xmlns='http://www.w3.org/2000/svg' width='400' height='200'>"
                    + "<rect width='400' height='200' fill='#e0c090'/><circle cx='200' cy='100' r='80' fill='#a05030'/></svg>",
            "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 30 60'>"
                    + "<path d='M 0 60 L 15 0 L 30 60 Z' fill='green'/></svg>" };

    /// A document with pictures, laid out by Java with the pictures of its
    /// header.
    private static Map<String, Object> exportPictures() throws IOException {
        MDCDocument document = new MDCDocument();
        for (String svg : PICTURES_SVG) {
            document.getPictures().add(svg.getBytes(StandardCharsets.UTF_8), "Fixture picture");
        }
        try {
            document.setHieroglyphicText(new MDCParserModelGenerator().parse(PICTURES_TEXT));
        } catch (Exception e) {
            throw new IOException(e);
        }
        String source = new MDCDocumentWriter().toMdC(document);
        JSeshStyle style = DocumentPreferencesStyleConverter.applyDocumentPreferences(
                document.getDocumentPreferences(), JSeshStyle.DEFAULT);
        PictureRepository pictures = new PictureRepository(document.getPictures());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", source);
        Map<String, Object> variants = new LinkedHashMap<>();
        for (String name : List.of("default", "columnsRtl")) {
            JSeshStyle variant = name.equals("default") ? style : LAYOUT_VARIANTS.get(name);
            variants.put(name, new LayoutExporter(variant, LayoutExporter.standardFonts(), pictures)
                    .export(document.getHieroglyphicText()));
        }
        result.put("variants", variants);
        return result;
    }

    private static List<Object> lex(String mdc) {
        List<Object> symbols = new ArrayList<>();
        MdcLexer lexer = MdcLexicon.instance().newLexer(mdc);
        lexer.setPhilologyAsSigns(true);
        Optional<MdcSymbol> symbol;
        while ((symbol = lexer.nextSymbol()).isPresent()) {
            MdcSymbol s = symbol.get();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", s.code());
            m.put("text", s.text());
            m.put("value", s.value());
            symbols.add(m);
        }
        return symbols;
    }

    private static void putAst(Map<String, Object> result, String key, String mdc, boolean philologyAsSigns) {
        try {
            MDCParser parser = new MDCParser();
            parser.setPhilologyAsSigns(philologyAsSigns);
            result.put(key, parser.parse(mdc));
        } catch (Exception e) {
            result.put(key + "Error", String.valueOf(e.getMessage()));
        }
    }

    private static Map<String, Object> exportCorpusFile(Path file) throws IOException {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("file", file.getFileName().toString());
        String source = Files.readString(file, StandardCharsets.UTF_8);
        if (source.startsWith("﻿")) {
            source = source.substring(1);
        }
        StringBuffer buffer = new StringBuffer(source);
        JSeshInfoReader infoReader = new JSeshInfoReader();
        infoReader.process(buffer, new MDCDocument());
        putAst(result, "ast", buffer.substring(infoReader.getNextPos()), true);
        try {
            MDCDocumentReader reader = new MDCDocumentReader();
            reader.failFast();
            MDCDocument document = reader.loadFile(file.toFile());
            result.put("preferences", new TreeMap<>(DocumentHeaderCodec.toHeader(document.getDocumentPreferences())));
            result.put("written", new MdCModelWriter().toMdC(document.getHieroglyphicText()));
        } catch (Exception e) {
            result.put("writtenError", String.valueOf(e.getMessage()));
        }
        return result;
    }
}
