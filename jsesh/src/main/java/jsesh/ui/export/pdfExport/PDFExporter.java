/*
 * Created on 4 may 2004
 *
 * S. Rosmorduc
 * This file is distributed according to the LGPL.
 */
package jsesh.ui.export.pdfExport;

import jsesh.render.style.PageSpecification;
import java.awt.Component;
import java.awt.Graphics2D;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.TreeMap;

import org.qenherkhopeshef.utils.PlatformDetection;

import com.lowagie.text.BadElementException;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.DefaultFontMapper;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

import jsesh.document.caret.MDCCaret;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.MdcComment;
import jsesh.model.tools.AlphabeticRuns;
import jsesh.model.HRule;
import jsesh.model.LineBreak;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.PageBreak;
import jsesh.model.AbsoluteTab;
import jsesh.model.TopItem;
import jsesh.model.HieroglyphicText;
import jsesh.model.constants.ScriptCode;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.style.FontSpecification;
import jsesh.render.style.GeometrySpecification;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;
import jsesh.ui.export.generic.ExportData;
import jsesh.ui.export.generic.ExportOptionPanel;
import jsesh.ui.export.generic.SelectionExporter;
import jsesh.utils.resources.ResourcesManager;

/**
 * Expert for exporting a Manuel de codage file to PDF, using the IText library.
 * We use the very complete and mature IText library (which we will also use for
 * RTF output. dwAw Hr aW.y pA nTr).
 *
 * <p>
 * This class was written quite fast, from a cut and paste of HTMLExporter. It
 * should be cleaned a lot.
 *
 * @author rosmord
 *
 */
public class PDFExporter {

    private PDFExportPreferences pdfExportPreferences;

    public PDFExporter() {
        pdfExportPreferences = new PDFExportPreferences();
    }

    /**
     * gets a panel suitable for option editing.
     *
     * @param parent
     * @param title
     * @return a panel
     */
    public ExportOptionPanel getOptionPanel(Component parent, String title) {
        return new JPDFOptionPanel(parent, title, pdfExportPreferences);
    }

    public void exportModel(HieroglyphicText model, MDCCaret caret, JSeshRenderContext renderContext)
            throws IOException {
        if (pdfExportPreferences.isEncapsulated()) {
            // PDFDataSaver is somehow redundant with PDFExporter...
            PDFDataSaver pdfDataSaver = new PDFDataSaver(renderContext,
                    pdfExportPreferences);
            FileOutputStream out = new FileOutputStream(
                    pdfExportPreferences.getFile());

            if (caret.hasSelection()) {
                // TODO WE SHOULD USE EXPORTDATA
                HieroglyphicText subModel = new HieroglyphicText();
                subModel.addAll(model.getTopItemsBetween(caret.getMinPosition(),
                        caret.getMaxPosition()));
                pdfDataSaver.writeSinglePagePDF(out, subModel);
            } else {
                List<MDCPosition> limits = model.getPageLimitsAround(caret.getInsertPosition());
                HieroglyphicText subModel = new HieroglyphicText();
                subModel.addAll(model.getTopItemsBetween(limits.get(0), limits.get(1)));
                pdfDataSaver.writeSinglePagePDF(out, subModel);
            }
        } else if (pdfExportPreferences.isRespectTextLayout()) {
            double scale = 1.0; // Change later.
            if (!caret.hasSelection()) {
                caret = MDCCaret.buildWholeTextCaret(model);
            }

            // A document page brings its own margins.
            JSeshStyle actualStyle = renderContext.jseshStyle().geometry().hasPage()
                    ? renderContext.jseshStyle()
                    : renderContext.jseshStyle().copy()
                            .geometry(g -> g
                                    .leftMargin(32.0)
                                    .topMargin(32.0))
                            .build();

            renderContext = new JSeshRenderContext(actualStyle, renderContext.hieroglyphShapeRepository(),
                    renderContext.pictureSource());

            ExportData exportData = new ExportData(renderContext,
                    caret, model, scale);

            // A paginated document gives the size of the PDF pages.
            PageSpecification documentPage = actualStyle.geometry().page();
            Rectangle pdfPageSize = documentPage.isPaginated()
                    ? new Rectangle((float) documentPage.pageWidth(), (float) documentPage.pageHeight())
                    : pdfExportPreferences.getPageRectangle();

            PDFGraphics2DFactory graphicFactory = new PDFGraphics2DFactory(
                    pdfExportPreferences, PDFExportHelper.buildCommentText(
                            actualStyle, renderContext.hieroglyphShapeRepository(), model), pdfPageSize);

            SelectionExporter selectionExporter = new SelectionExporter(
                    exportData, graphicFactory);

            selectionExporter.exportToPages();
            graphicFactory.close();
        } else {
            try {
                // TODO : correct the architecture. We are sending strange
                // drawing specifications here
                // It would be way better to initialize drawingSpecifications
                // once and for all for this class, and to get them when needed.
                String mdcText = PDFExportHelper.buildCommentText(
                        renderContext.jseshStyle(),
                        renderContext.hieroglyphShapeRepository(),
                        model);
                IPDFExporterAux visitor = new IPDFExporterAux(mdcText, renderContext);

                model.accept(visitor);
                visitor.close();

            } catch (DocumentException e) {
                e.printStackTrace();
                throw new RuntimeException(e);
            }
        }
    }

    /**
     * Data for graphical element cache.
     *
     * @author rosmord
     *
     *         TODO document the type TemplateInfo
     */
    static private class TemplateInfo {

        PdfTemplate template;

        double dx, dy;
    }

    private class IPDFExporterAux extends ModelElementDeepAdapter {

        Document pdfDocument;

        PdfWriter writer;

        Paragraph currentParagraph;

        /**
         * Font oriented stuff.
         */
        Font translitFont;

        Font italicFont;

        Font romanFont;

        Font boldFont;

        /**
         * The font mapper is used to transform awt fonts into pdf fonts. If we
         * don't provide one, fonts in embedded graphics might be incorrect.
         */
        DefaultFontMapper fontMapper;

        /**
         * A cache for all drawn elements. That way, a given cadrat is only
         * stored once in the document, even if it's repeated.
         */
        TreeMap<TopItem, TemplateInfo> imageCache;

        JSeshRenderContext renderContext;

        public IPDFExporterAux(String comment, JSeshRenderContext renderContext) throws IOException,
                DocumentException {

            this.renderContext = new JSeshRenderContext(fixStyle(renderContext.jseshStyle()),
                    renderContext.hieroglyphShapeRepository(), renderContext.pictureSource());
            /*
             * Create various utilitary objects.
             */
            imageCache = new TreeMap<TopItem, TemplateInfo>();
            prepareFonts();

            /*
             * Create the PDF document itself :
             */
            pdfDocument = new Document();

            pdfDocument.setPageSize(pdfExportPreferences.getPageRectangle());

            writer = PdfWriter.getInstance(pdfDocument, new FileOutputStream(
                    pdfExportPreferences.getFile()));

            if (pdfExportPreferences.isShowPageNumbers()) {
                writer.setPageEvent(new PDFPageNumberHandler());
            }
            /*
             * Headers can be added only <em>after</em> the getInstance call,
             * but before the call to open().
             */

            pdfDocument.addTitle(pdfExportPreferences.getTitle());
            pdfDocument.addAuthor(pdfExportPreferences.getAuthor());
            pdfDocument.addSubject(pdfExportPreferences.getSubject());
            pdfDocument.addKeywords(pdfExportPreferences.getKeywords());
            pdfDocument.addCreator("JSesh");
            pdfDocument.addSubject(comment);
            currentParagraph = null;

            pdfDocument.open();
        }

        /**
         * Fix a style - ensure CMYK color space, and zero margins.
         * 
         * @param jseshStyle a style to fix.
         * @return the fixed style.
         */
        private JSeshStyle fixStyle(JSeshStyle jseshStyle) {
            boolean hadPage = jseshStyle.geometry().hasPage();
            return PDFExportHelper.ensureCMYKColorSpace(jseshStyle)
                    .geometry(g -> {
                        g.leftMargin(0.1);
                        if (hadPage) {
                            // The page's top margin would be added to each item.
                            g.topMargin(0.0);
                        }
                        // iText does the page layout: items are drawn one by one.
                        return g.page(PageSpecification.NONE);
                    }).build();
        }

        /**
         * Initialize the objects which represent the various fonts used in the
         * document.
         *
         * @throws DocumentException
         * @throws IOException
         */
        private void prepareFonts() throws DocumentException, IOException {
            fontMapper = new DefaultFontMapper();

            FontSpecification jseshFonts = renderContext.jseshStyle().fonts();

            if (jseshFonts
                    .getFont(ScriptCode.TRANSLITERATION)
                    .getName()
                    .equals(ResourcesManager.getInstance()
                            .getMdcTransliterationFont().getName())) {
                // Build fonts to use

                BaseFont bf = BaseFont.createFont(
                        "/jseshResources/fonts/MDCTranslitLC.ttf",
                        BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                translitFont = new Font(bf, jseshFonts.getFont(
                        ScriptCode.TRANSLITERATION).getSize());
                fontMapper.putName("MDCTranslitLC",
                        new DefaultFontMapper.BaseFontParameters(
                                "/jseshResources/fonts/MDCTranslitLC.ttf"));
            } else {
                java.awt.Font g2dTranslitFont = jseshFonts
                        .getFont(ScriptCode.TRANSLITERATION);
                translitFont = FontFactory.getFont(g2dTranslitFont.getName(),
                        BaseFont.IDENTITY_H, true, g2dTranslitFont.getSize());

                fontMapper.putName(g2dTranslitFont.getName(),
                        new DefaultFontMapper.BaseFontParameters(
                                g2dTranslitFont.getName()));
            }
            romanFont = FontFactory.getFont(FontFactory.TIMES, 12, Font.NORMAL);
            italicFont = FontFactory
                    .getFont(FontFactory.TIMES, 12, Font.ITALIC);
            boldFont = FontFactory.getFont(FontFactory.TIMES, 12, Font.BOLD);

        }

        /**
         * Method to call when the document creation is finished.
         */
        public void close() {
            // I had forgotten the following line.
            // Thanks to Christian Bayer for pointing out that some lines
            // disapeared in the pdf.
            flushParagraph();
            pdfDocument.close();
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementAdapter#visitHieroglyphicText(jsesh.model
         * .HieroglyphicText)
         */
        @Override
        public void visitHieroglyphicText(HieroglyphicText t) {
            try {
                int i = 0;
                startPage();
                while (i < t.getNumberOfChildren()) {
                    if (t.getChildAt(i) instanceof AlphabeticCharacter c) {
                        // Characters are written by runs.
                        int end = AlphabeticRuns.runEnd(t, i, false);
                        writeText(c.getScript(), t, i, end);
                        i = end;
                    } else {
                        t.getChildAt(i).accept(this);
                        i++;
                    }
                }
                closePage(false);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementDeepAdapter#visitHRule(jsesh.model
         * .HRule)
         */
        @Override
        public void visitHRule(HRule h) {
            GeometrySpecification geom = renderContext.jseshStyle().geometry();
            PdfContentByte cb = writer.getDirectContent();

            // float lineWidth;
            float x1;
            float x2;

            x1 = (float) (h.getStartPos() * geom.tabUnitWidth());
            x2 = (float) (h.getEndPos() * geom.tabUnitWidth());

            float y = writer.getVerticalPosition(false);
            if (h.getType() == 'l') {
                cb.setLineWidth((float) geom.fineLineWidth());
            } else {
                cb.setLineWidth((float) geom.wideLineWidth());
            }
            cb.moveTo(x1, y);
            cb.lineTo(x2, y);
            cb.stroke();

            /*
             * Graphic pdfGraphics= new Graphic();
             * 
             * //float lineWidth; float x1; float x2;
             * 
             * x1= h.getStartPos() drawingSpecifications.getTabUnitWidth(); x2=
             * h.getEndPos() drawingSpecifications.getTabUnitWidth();
             * 
             * float y= writer.getVerticalPosition(false); if (h.getType()==
             * 'l')
             * pdfGraphics.setLineWidth(drawingSpecifications.getFineLineWidth
             * ()); else
             * pdfGraphics.setLineWidth(drawingSpecifications.getWideLineWidth
             * ()); pdfGraphics.moveTo(x1, y); pdfGraphics.lineTo(x2, y);
             * pdfGraphics.stroke(); try {
             * 
             * pdfDocument.add(pdfGraphics); } catch (DocumentException
             * exception) { exception.printStackTrace(); }
             */
        }

        /// Comments are not exported.
        @Override
        public void visitComment(MdcComment c) {
        }

        /// Writes the run of alphabetic text between start and end.
        private void writeText(ScriptCode script, HieroglyphicText t, int start, int end) {
            FontSpecification fontInfo = renderContext.jseshStyle().fonts();
            Font f;
            switch (script) {
                case LATIN:
                    f = romanFont;
                    break;
                case BOLD:
                    f = boldFont;
                    break;
                case ITALIC:
                    f = italicFont;
                    break;
                case TRANSLITERATION:
                    f = translitFont;
                    break;
                default:
                    return;
            }
            write(AlphabeticRuns.displayText(t, start, end, fontInfo.transliterationEncoding()), f);
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementAdapter#visitPageBreak(jsesh.model
         * .PageBreak)
         */
        @Override
        public void visitPageBreak(PageBreak b) {
            flushParagraph();
            if (pdfExportPreferences.isRespectPages()) {
                pdfDocument.newPage();
            } else {
                // Nothing to do ?
            }
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementAdapter#visitLineBreak(jsesh.model
         * .LineBreak)
         */
        @Override
        public void visitLineBreak(LineBreak b) {
            if (currentParagraph == null) {
                // Empty paragraphs are ignored by IText.
                // Hence, we create a fake paragraph with a white space.
                currentParagraph = new Paragraph();
                currentParagraph.add(new Chunk(" "));
            }
            flushParagraph();
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementDeepAdapter#visitTopItem(jsesh.model
         * .TopItem)
         */
        @Override
        public void visitTopItem(TopItem t) {
            drawElement(t);
        }

        /*
         * (non-Javadoc)
         * 
         * @see
         * jsesh.model.ModelElementDeepAdapter#visitAbsoluteTab(jsesh.model
         * .AbsoluteTab)
         */
        @Override
        public void visitAbsoluteTab(AbsoluteTab t) {
            var geom = renderContext.jseshStyle().geometry();
            // IText has no tabulation system. Hence, we simply draw a white
            // space
            // It's currently false, but better than nothing.
            // drawElement(t);
            if (currentParagraph != null) {
                currentParagraph
                        .setSpacingAfter(-currentParagraph.getLeading());
                flushParagraph();
            }

            currentParagraph = new Paragraph();
            currentParagraph.setIndentationLeft((float) (t.getStopPos()
                    * geom.tabUnitWidth()));
        }

        /**
         * Add an element to the current paragraph.
         *
         * @param s
         */
        private void write(String s, Font font) {
            addChunck(new Chunk(s, font));
        }

        public void flushParagraph() {
            var geom = renderContext.jseshStyle().geometry();
            if (currentParagraph != null) {
                try {
                    float space = (float) geom.lineSkip();
                    // if (currentParagraph.getMultipliedLeading() < space)
                    // currentParagraph.setLeading(space);
                    // currentParagraph.setLeading(0,1);
                    // currentParagraph.setSpacingAfter(space/2);
                    // currentParagraph.setSpacingBefore(space/2);
                    currentParagraph.setLeading(space
                            + currentParagraph.getLeading());
                    pdfDocument.add(currentParagraph);
                } catch (DocumentException e) {
                    e.printStackTrace();
                }
            }
            currentParagraph = null;
        }

        /**
         * Creates or retrieve a drawing of the model element, and insert it
         * into the list of elements.
         *
         * @param elt
         */
        private void drawElement(TopItem elt) {
            var geom = renderContext.jseshStyle().geometry();

            TemplateInfo templateInfo = imageCache.get(elt);
            // scale Compute

            double scale = (double) pdfExportPreferences.getLineHeight()
                    / geom.maxCadratHeight();

            if (templateInfo == null) {
                HieroglyphicText smallModel = new HieroglyphicText();
                smallModel.addTopItem((TopItem) (elt.deepCopy()));

                MDCView view = JSeshTechRenderContext.applyWithDefaultTechContext(techContext -> {
                    ViewBuilder builder = new ViewBuilder();
                    return builder.buildView(smallModel,
                            renderContext, techContext);
                });

                if (view.getWidth() == 0 || view.getHeight() == 0) {
                    return;
                }

                ViewDrawer drawer = new ViewDrawer();

                PdfContentByte cb = writer.getDirectContent();

                float width = (float) (view.getWidth() * scale);
                float height = (float) (view.getHeight() * scale);

                // Compute the size
                // (int) (view.getWidth() * scale),
                // (int) (view.getHeight() * scale) + 12,
                templateInfo = new TemplateInfo();
                // TODO : improve inter-sign spacing.
                templateInfo.template = cb.createTemplate(width, height);

                Graphics2D g = templateInfo.template.createGraphics(width,
                        height, fontMapper);

                JSeshTechRenderContext techContext = JSeshTechRenderContext.buildSimpleContext(g);

                g.setColor(renderContext.jseshStyle().painting().blackColor());
                g.scale(scale, scale);
                drawer.setShadeAfter(false);
                drawer.draw(g, renderContext, techContext, view);
                // g.setColor(Color.RED);
                // g.draw(new Rectangle2D.Float(0, 0, view.getWidth(),
                // view.getHeight()));
                g.dispose();
                // imageCache.put(elt,tp);
                // Vertical ajustment (for cartouches for instance).
                double deltay = 0;
                if (view.getFirstSubView() != null) {
                    deltay = view.getFirstSubView().getDeltaBaseY() * scale;
                }
                templateInfo.dx = 0;
                templateInfo.dy = -6.0 + deltay;
                templateInfo.template
                        .setLeading((float) (view.getHeight() * scale));
                imageCache.put(elt, templateInfo);
            }
            try {
                Image img = Image.getInstance(templateInfo.template);
                Chunk chunk = new Chunk(img, (float) templateInfo.dx,
                        (float) templateInfo.dy, true);
                addChunck(chunk);
                // Add a space.
                addChunck(new Chunk(' ')
                        .setHorizontalScaling(getInterCadratSkip()));
                // The actual "good" size is next to impossible to compute. We
                // should create a special drawing for it
                // addChunck(new
                // Chunk('
                // ').setHorizontalScaling((float)(drawingSpecifications.getSmallSkip()*scale)));
                if (templateInfo.template.getLeading() > currentParagraph
                        .getLeading()) {
                    currentParagraph.setLeading(templateInfo.template
                            .getLeading());
                }
            } catch (BadElementException e) {
                throw new RuntimeException(e);
            }
        }

        private float getInterCadratSkip() {
            return 0.3f * pdfExportPreferences.getLineHeight() / 14.0f;
        }

        /**
         * Adds data to the current paragraph, creating one if needed.
         *
         * @param chunk
         */
        // private void addChunck(Chunk chunk) {
        private void addChunck(Element chunk) {
            if (currentParagraph == null) {
                currentParagraph = new Paragraph();
            }
            currentParagraph.add(chunk);

        }

        private void startPage() throws IOException {
        }

        private void closePage(boolean hasNext) {
        }

        /**
         * Helper class for dealing with page numbers.
         *
         * @author rosmord
         *
         */
        public class PDFPageNumberHandler extends PdfPageEventHelper {

            @Override
            public void onStartPage(PdfWriter arg0, Document arg1) {

            }

            @Override
            public void onEndPage(PdfWriter writer, Document document) {
                // From an example in the IText tutorial.
                PdfContentByte cb = writer.getDirectContent();
                cb.saveState();
                // compose the footer
                String text = "" + writer.getPageNumber();
                float textSize = romanFont.getBaseFont()
                        .getWidthPoint(text, 12);
                float textBase = document.bottom() - 20;
                cb.beginText();
                cb.setFontAndSize(romanFont.getBaseFont(), 12);
                // for odd pagenumbers, show the footer at the left
                if ((writer.getPageNumber() & 1) == 1) {
                    cb.setTextMatrix(document.left(), textBase);
                    cb.showText(text);
                    cb.endText();
                } // for even numbers, show the footer at the right
                else {
                    float adjust = romanFont.getBaseFont().getWidthPoint("0",
                            12);
                    cb.setTextMatrix(document.right() - textSize - adjust,
                            textBase);
                    cb.showText(text);
                    cb.endText();
                }
                cb.restoreState();
            }
        }
    }

    public PDFExportPreferences getPdfExportPreferences() {
        return pdfExportPreferences;
    }

    public void setPdfExportPreferences(
            PDFExportPreferences pdfExportPreferences) {
        this.pdfExportPreferences = pdfExportPreferences;
    }

    // On the mac, look for the user's fonts.
    static {
        if (PlatformDetection.getPlatform() == PlatformDetection.MACOSX) {
            FontFactory
                    .registerDirectory(PlatformDetection.getMacUserFontDir());
        }
    }
}
