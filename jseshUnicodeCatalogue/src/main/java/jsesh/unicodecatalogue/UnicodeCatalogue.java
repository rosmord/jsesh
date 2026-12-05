/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */
package jsesh.unicodecatalogue;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.PageSize;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;

import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.glyphs.shape.ShapeChar;
import jsesh.model.unicode.MdcUnicodeTable;
import jsesh.signcodes.ManuelDeCodage;

/// Writes a PDF catalogue of the signs of the JSesh embedded fonts which have a
/// Unicode equivalent.
///
/// For each sign, a row shows its code, the JSesh glyph, the glyph of the
/// Unicode string JSesh exports for it (drawn with a Unicode hieroglyphic
/// font, such as Mark-Jan Nederhof's NewGardiner or Andrew Glass's Egyptian
/// Text), and the code points of this string. The purpose is to check the
/// MdC → Unicode table ([MdcUnicodeTable]) by eye.
///
/// Signs whose Unicode string can't be displayed by the font are flagged in
/// red. Approximate equivalents (exported by JSesh only on request) are in
/// green.
///
/// The sources for Unicode equivalence are :
/// 
/// - the original file which was built a few years ago for the first batch of Unicode hieroglyphs
/// - a file provided by Mark-Jan Nederhof
/// 
/// Usage: `UnicodeCatalogue <font file> <output pdf>`. Normally run with
/// `./gradlew :jseshUnicodeCatalogue:run`.
public final class UnicodeCatalogue {

    private static final Rectangle PAGE = PageSize.A4;
    private static final float MARGIN = 36;
    private static final float HEADER_HEIGHT = 24;
    private static final float COLUMN_GAP = 18;
    private static final int COLUMNS = 2;
    private static final float ROW_HEIGHT = 36;
    /// Height given to a full-height sign (A1), in points.
    private static final float SIGN_HEIGHT = 26;
    /// Maximal width of a sign box, in points.
    private static final float SIGN_BOX_WIDTH = 50;
    private static final float CODE_WIDTH = 46;
    private static final float CELL_PADDING = 6;

    private static final float LABEL_SIZE = 8;
    private static final float CODE_SIZE = 9;
    private static final float SMALL_SIZE = 6;

    private static final Color MISSING_COLOR = new Color(200, 0, 0);
    /// Approximate equivalents, in green as in M.-J. Nederhof's tables.
    private static final Color APPROXIMATE_COLOR = new Color(0, 128, 0);
    private static final Color RULE_COLOR = new Color(190, 190, 190);

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    /// One line of the catalogue.
    private record Entry(String code, ShapeChar shape, String unicode, boolean approximate, boolean displayable) {
    }

    private final HieroglyphShapeRepository repository;
    private final Font unicodeFont;
    /// Fonts of the alphabetic texts. These are standard PDF fonts: the texts
    /// are written as real PDF text, which can be selected and copied.
    private final BaseFont labelFont;
    private final BaseFont codeFont;
    private final BaseFont smallFont;
    /// Scale of the JSesh glyphs (A1 is [#SIGN_HEIGHT] high).
    private final double jseshScale;

    private UnicodeCatalogue(HieroglyphShapeRepository repository, Font unicodeFont)
            throws IOException, DocumentException {
        this.repository = repository;
        this.labelFont = standardFont(BaseFont.HELVETICA);
        this.codeFont = standardFont(BaseFont.HELVETICA_BOLD);
        this.smallFont = standardFont(BaseFont.COURIER);
        ShapeChar a1 = repository.get(ManuelDeCodage.getInstance().getA1Code());
        this.jseshScale = SIGN_HEIGHT / a1.getBbox().getHeight();
        // Font size such that A1 (U+13000) is SIGN_HEIGHT high.
        Font probe = unicodeFont.deriveFont(100f);
        double a1Height = new TextLayout("𓀀", probe, FRC).getOutline(null).getBounds2D().getHeight();
        if (a1Height <= 0) {
            a1Height = 100; // The font has no A1: use its em size.
        }
        this.unicodeFont = unicodeFont.deriveFont((float) (100 * SIGN_HEIGHT / a1Height));
    }

    private static BaseFont standardFont(String name) throws IOException, DocumentException {
        return BaseFont.createFont(name, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
    }

    public static void main(String[] args) throws IOException, FontFormatException, DocumentException {
        if (args.length != 2) {
            System.err.println("Usage: UnicodeCatalogue <font file> <output pdf>");
            System.exit(1);
        }
        File fontFile = new File(args[0]);
        if (!fontFile.isFile()) {
            System.err.println("Font file not found: " + fontFile
                    + "\nPass a Unicode hieroglyphic font with -Pfont=<path>.");
            System.exit(1);
        }
        Font font = Font.createFont(Font.TRUETYPE_FONT, fontFile);
        File output = new File(args[1]);
        if (output.getParentFile() != null) {
            output.getParentFile().mkdirs();
        }
        UnicodeCatalogue catalogue = new UnicodeCatalogue(PredefinedFonts.buildAllEmbeddedFonts(), font);
        List<Entry> entries = catalogue.collectEntries();
        try (OutputStream out = new FileOutputStream(output)) {
            catalogue.write(entries, out);
        }
        long missing = entries.stream().filter(e -> !e.displayable()).count();
        System.out.println("Wrote " + entries.size() + " signs (" + missing + " not displayable by "
                + font.getFontName() + ") to " + output);
    }

    /// The signs with a Unicode equivalent, sorted by code.
    private List<Entry> collectEntries() {
        ManuelDeCodage mdc = ManuelDeCodage.getInstance();
        TreeSet<String> codes = new TreeSet<>(ManuelDeCodage.getCodeComparator());
        for (String code : repository.getCodes()) {
            if (code.endsWith("_BOLD")) {
                continue; // Small body variants.
            }
            String canonical = mdc.getCanonicalCode(code).code();
            if (MdcUnicodeTable.INSTANCE.hasUnicode(canonical, true)) {
                codes.add(canonical);
            }
        }
        List<Entry> result = new ArrayList<>();
        for (String code : codes) {
            ShapeChar shape = repository.get(mdc.getCanonicalCode(code));
            if (shape == null) {
                continue;
            }
            String unicode = MdcUnicodeTable.INSTANCE.getUnicodeFor(code, true);
            result.add(new Entry(code, shape, unicode, MdcUnicodeTable.INSTANCE.isApproximate(code),
                    isDisplayable(unicode)));
        }
        return result;
    }

    /// Can the font display the signs of this string? Variation selectors are
    /// not checked: fonts rarely have glyphs for them.
    private boolean isDisplayable(String unicode) {
        return unicode.codePoints()
                .filter(c -> !(c >= 0xFE00 && c <= 0xFE0F))
                .allMatch(unicodeFont::canDisplay);
    }

    private void write(List<Entry> entries, OutputStream out) throws DocumentException {
        Document document = new Document(PAGE);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        document.addTitle("JSesh signs and their Unicode equivalents");
        document.addCreator("JSesh");
        document.open();
        PdfContentByte cb = writer.getDirectContent();

        float pageWidth = PAGE.getWidth();
        float pageHeight = PAGE.getHeight();
        float columnWidth = (pageWidth - 2 * MARGIN - (COLUMNS - 1) * COLUMN_GAP) / COLUMNS;
        int rowsPerColumn = (int) ((pageHeight - 2 * MARGIN - HEADER_HEIGHT) / ROW_HEIGHT);
        int perPage = rowsPerColumn * COLUMNS;
        int pageCount = (entries.size() + perPage - 1) / perPage;

        for (int page = 0; page < pageCount; page++) {
            if (page > 0) {
                document.newPage();
            }
            Graphics2D g = cb.createGraphicsShapes(pageWidth, pageHeight);
            try {
                drawHeader(cb, g, page + 1, pageCount, pageWidth);
                int first = page * perPage;
                int last = Math.min(entries.size(), first + perPage);
                for (int i = first; i < last; i++) {
                    int index = i - first;
                    int column = index / rowsPerColumn;
                    int row = index % rowsPerColumn;
                    float x = MARGIN + column * (columnWidth + COLUMN_GAP);
                    float y = MARGIN + HEADER_HEIGHT + row * ROW_HEIGHT;
                    drawEntry(cb, g, entries.get(i), x, y, columnWidth);
                }
            } finally {
                g.dispose();
            }
        }
        document.close();
    }

    private void drawHeader(PdfContentByte cb, Graphics2D g, int page, int pageCount, float pageWidth) {
        float baseline = MARGIN + 10;
        drawText(cb, labelFont, LABEL_SIZE, Color.BLACK, MARGIN, baseline,
                "JSesh signs and their Unicode equivalents — Unicode font: " + unicodeFont.getFontName());
        String pageLabel = page + " / " + pageCount;
        float w = labelFont.getWidthPoint(pageLabel, LABEL_SIZE);
        drawText(cb, labelFont, LABEL_SIZE, Color.BLACK, pageWidth - MARGIN - w, baseline, pageLabel);
        g.setColor(RULE_COLOR);
        g.draw(new Line2D.Float(MARGIN, MARGIN + HEADER_HEIGHT - 4, pageWidth - MARGIN, MARGIN + HEADER_HEIGHT - 4));
    }

    private void drawEntry(PdfContentByte cb, Graphics2D g, Entry entry, float x, float y, float width) {
        float middle = y + ROW_HEIGHT / 2;
        Color textColor = !entry.displayable() ? MISSING_COLOR
                : entry.approximate() ? APPROXIMATE_COLOR : Color.BLACK;

        float codeWidth = codeFont.getWidthPoint(entry.code(), CODE_SIZE);
        float codeSize = CODE_SIZE * Math.min(1, (CODE_WIDTH - CELL_PADDING) / codeWidth);
        drawText(cb, codeFont, codeSize, textColor, x, middle + 3, entry.code());

        float jseshX = x + CODE_WIDTH;
        float unicodeX = jseshX + SIGN_BOX_WIDTH + CELL_PADDING;
        float boxTop = y + (ROW_HEIGHT - SIGN_HEIGHT) / 2;

        g.setColor(Color.BLACK);
        AffineTransform jseshTransform = AffineTransform.getScaleInstance(jseshScale, jseshScale);
        Shape jseshShape = jseshTransform.createTransformedShape(entry.shape().getShape());
        fillInBox(g, jseshShape, jseshX, boxTop);

        if (entry.displayable()) {
            Shape unicodeShape = new TextLayout(entry.unicode(), unicodeFont, FRC).getOutline(null);
            g.setColor(entry.approximate() ? APPROXIMATE_COLOR : Color.BLACK);
            fillInBox(g, unicodeShape, unicodeX, boxTop);
        } else {
            g.setColor(MISSING_COLOR);
            g.draw(new Rectangle2D.Float(unicodeX, boxTop, SIGN_HEIGHT, SIGN_HEIGHT));
            g.draw(new Line2D.Float(unicodeX, boxTop, unicodeX + SIGN_HEIGHT, boxTop + SIGN_HEIGHT));
        }

        float textX = unicodeX + SIGN_BOX_WIDTH + CELL_PADDING;
        List<String> codePoints = entry.unicode().codePoints()
                .mapToObj(c -> String.format("U+%04X", c))
                .collect(Collectors.toList());
        float lineY = middle - (codePoints.size() - 1) * 3.5f + 2;
        for (String cp : codePoints) {
            drawText(cb, smallFont, SMALL_SIZE, textColor, textX, lineY, cp);
            lineY += 7;
        }

        g.setColor(RULE_COLOR);
        g.draw(new Line2D.Float(x, y + ROW_HEIGHT, x + width, y + ROW_HEIGHT));
    }

    /// Writes selectable text. The coordinates are those of the Graphics2D
    /// (origin at the top left of the page), `y` being the baseline.
    private static void drawText(PdfContentByte cb, BaseFont font, float size, Color color,
            float x, float y, String text) {
        // The graphics state is shared with the Graphics2D, which would not
        // know that the fill colour has changed.
        cb.saveState();
        cb.beginText();
        cb.setFontAndSize(font, size);
        cb.setColorFill(color);
        cb.setTextMatrix(x, PAGE.getHeight() - y);
        cb.showText(text);
        cb.endText();
        cb.restoreState();
    }

    /// Draws a shape whose top-left corner is moved to (x, top). It is scaled
    /// down if it doesn't fit in the sign box; otherwise its size is kept, so
    /// that the relative sizes of the signs are visible. Small signs are
    /// vertically centred.
    private void fillInBox(Graphics2D g, Shape shape, float x, float top) {
        Rectangle2D bounds = shape.getBounds2D();
        if (bounds.isEmpty()) {
            return;
        }
        double scale = Math.min(1, Math.min(SIGN_BOX_WIDTH / bounds.getWidth(), SIGN_HEIGHT / bounds.getHeight()));
        double w = bounds.getWidth() * scale;
        double h = bounds.getHeight() * scale;
        AffineTransform t = new AffineTransform();
        t.translate(x + (SIGN_BOX_WIDTH - w) / 2, top + (SIGN_HEIGHT - h) / 2);
        t.scale(scale, scale);
        t.translate(-bounds.getMinX(), -bounds.getMinY());
        g.fill(t.createTransformedShape(shape));
    }
}
