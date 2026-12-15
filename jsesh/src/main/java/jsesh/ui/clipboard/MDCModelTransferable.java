/**
 * author : Serge ROSMORDUC
 * This file is distributed according to the LGPL (GNU lesser public license)
 */
package jsesh.ui.clipboard;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.List;

import org.qenherkhopeshef.graphics.pict.MacPictGraphics2D;
import org.qenherkhopeshef.graphics.vectorClipboard.EMFTransferable;

import jsesh.document.embeddedsigns.EmbeddedSign;
import jsesh.document.embeddedsigns.EmbeddedSignShapeRepository;
import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.export.emf.EmbeddableEMFSimpleDrawer;
import jsesh.ui.export.pdfExport.PDFDataSaver;
import jsesh.ui.export.rtf.RTFExportPreferences;
import jsesh.ui.export.rtf.RTFExporter;
import jsesh.ui.export.html.HTMLClipboardExporter;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.model.unicode.MdCToUnicodeConverter;
import jsesh.model.ListOfTopItems;
import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.MDCDrawingFacade;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;

/**
 * Transfert handler for Manuel de Codage texts. Can provide manuel de codage
 * structured data (ListOfTopItems), RTF text, images, plain text. One problem
 * is that some of these can be way too large. For instance, bitmap pictures can
 * consume all your memory. Alas, some softwares (an, it seems, Java software)
 * tend to ask for all flavors when pasting.
 *
 * Thus we have to restrict what is copied.
 *
 * @author Serge Rosmorduc
 */
public class MDCModelTransferable implements Transferable {

    private final HieroglyphicText text;

    private RTFExportPreferences rtfPreferences;

    private JSeshRenderContext jseshRenderContext;

    private final int maxBitmapWidth;
    private final int maxBitmapHeight;

    private final DataFlavor dataFlavors[];

    /// The embedded signs the text uses (`sign1`...).
    private final List<EmbeddedSign> embeddedSigns;

    /// The pictures the text uses (`%picture[ref=pic1]`).
    private final List<EmbeddedPicture> pictures;

    private boolean unicodeText = false;
    private boolean unicodeFormatControls = false;
    private boolean unicodeApproximations = false;

    /**
     * Create a MDCModelTransferable.
     * Note that there are a lot of parameters.
     * We need
     * 
     * @param dataFlavors
     * @param list
     * @param mdcClipboardPreferences
     * @param rtfExportPreferences
     * @param renderContext
     *
     * If the text uses signs embedded in its document (found through the
     * shape repository of the render context), or pictures (found through its
     * picture source), {@link JSeshPasteFlavors#JSeshFragmentFlavor}
     * replaces {@link JSeshPasteFlavors#ListOfTopItemsFlavor} in the flavors.
     */
    public MDCModelTransferable(DataFlavor[] dataFlavors, HieroglyphicText list,
            RTFExportPreferences rtfExportPreferences,
            JSeshRenderContext renderContext) {
        this.text = list;
        maxBitmapWidth = 2000;
        maxBitmapHeight = 2000;
        this.rtfPreferences = rtfExportPreferences;
        this.jseshRenderContext = renderContext;
        this.embeddedSigns = EmbeddedSignShapeRepository
                .usedIn(list, renderContext.hieroglyphShapeRepository()).asList();
        this.pictures = renderContext.pictureSource().getPictureList()
                .map(l -> l.restrictedTo(EmbeddedPictureList.usedIn(list)).asList())
                .orElse(List.of());
        this.dataFlavors = !needsFragment() ? dataFlavors
                : Arrays.stream(dataFlavors)
                        .map(f -> JSeshPasteFlavors.ListOfTopItemsFlavor.equals(f)
                                ? JSeshPasteFlavors.JSeshFragmentFlavor : f)
                        .toArray(DataFlavor[]::new);
    }

    /**
     * Choose the content of the plain text flavor.
     *
     * @param unicodeText true for Unicode hieroglyphs, false (default) for
     * Manuel de Codage code.
     * @return this transferable.
     */
    public MDCModelTransferable withUnicodeText(boolean unicodeText) {
        this.unicodeText = unicodeText;
        return this;
    }

    /**
     * Choose whether the Unicode plain text uses the Unicode 17 format
     * controls. Only used if Unicode text was requested.
     *
     * @return this transferable.
     */
    public MDCModelTransferable withUnicodeFormatControls(boolean unicodeFormatControls) {
        this.unicodeFormatControls = unicodeFormatControls;
        return this;
    }

    /// Choose whether the Unicode plain text uses approximate equivalents
    /// (see [jsesh.model.unicode.MdcUnicodeTable]). Only used if Unicode text was
    /// requested.
    ///
    /// @param unicodeApproximations true to use them.
    /// @return this transferable.
    public MDCModelTransferable withUnicodeApproximations(boolean unicodeApproximations) {
        this.unicodeApproximations = unicodeApproximations;
        return this;
    }

    public void setJSeshStyle(JSeshStyle style) {
        // A bit convoluted, a simple call to jseshRenderContext constructor would do.
        // But we are consistent.
        this.jseshRenderContext = this.jseshRenderContext.copy().jseshStyle(style).build();                
    }

    /// Does the text need the signs or pictures of its document?
    private boolean needsFragment() {
        return !embeddedSigns.isEmpty() || !pictures.isEmpty();
    }

    @Override
    public DataFlavor[] getTransferDataFlavors() {
        return dataFlavors;
    }

    @Override
    public boolean isDataFlavorSupported(DataFlavor flavor) {
        DataFlavor[] flavors = getTransferDataFlavors();
        return Arrays.asList(flavors).contains(flavor);
    }

    @Override
    public Object getTransferData(DataFlavor flavor)
            throws UnsupportedFlavorException, IOException {
        Object result;

        if (JSeshPasteFlavors.RTFFlavor.equals(flavor)) {
            result = getRtfData();
        } else if (DataFlavor.stringFlavor.equals(flavor)) {
            return getStringData();
        } else if (JSeshPasteFlavors.ListOfTopItemsFlavor.equals(flavor) && !needsFragment()) {
            return getItemListData();
        } else if (JSeshPasteFlavors.JSeshFragmentFlavor.equals(flavor) && needsFragment()) {
            return new JSeshFragment(getItemListData(), embeddedSigns, pictures);
        } else if (DataFlavor.imageFlavor.equals(flavor)) {
            result = getImageData();
        } else if (JSeshPasteFlavors.MACPictFlavor.equals(flavor)) {
            result = getMacPictData();
        } else if (JSeshPasteFlavors.PDFFlavor.equals(flavor)) {
            result = getPDFData();
        } else if (EMFTransferable.EMF_FLAVOR.equals(flavor)) {
            result = getEMFData();
        } else if (JSeshPasteFlavors.HTMLFlavor.equals(flavor)) {
            result = getHtmlData();
        } else {
            throw new UnsupportedFlavorException(flavor);
        }
        return result;
    }

    /**
     * build and return binary EMF data for the clipboard.
     *
     * @return a ByteArrayInputStream
     * @throws IOException
     */
    private ByteArrayInputStream getEMFData() throws IOException {
        JSeshRenderContext marginLessContext = createEmbeddedRenderContext();
        MdCModelWriter mdCModelWriter = new MdCModelWriter();
        String mdc = mdCModelWriter.toMdC(text);
        EmbeddableEMFSimpleDrawer drawer = new EmbeddableEMFSimpleDrawer(marginLessContext,
                rtfPreferences.cadratHeight(),
                mdc);
        drawer.drawHieroglyphicText(text);
        return new ByteArrayInputStream(drawer.getBytes());
    }

    /// Builds the HTML flavor: see [HTMLClipboardExporter].
    ///
    /// @return an HTML document (empty body for an empty text).
    private String getHtmlData() {
        RTFExportPreferences prefs = rtfPreferences == null ? new RTFExportPreferences() : rtfPreferences;
        return new HTMLClipboardExporter(jseshRenderContext, prefs).export(text);
    }

    /**
     * Get pdf as binary content for the clipboard.
     *
     * @return the pdf
     * @throws IOException
     */
    private ByteArrayInputStream getPDFData() throws IOException {
       
        // Target Cadrat height, in points.
        double targetHeight = rtfPreferences.cadratHeight();
        double maxCadratHeight = jseshRenderContext.jseshStyle().geometry().maxCadratHeight();        
        double scale = targetHeight / maxCadratHeight;
        PDFDataSaver pdfDataSaver = new PDFDataSaver(jseshRenderContext);
        pdfDataSaver.setScale(scale);
        return pdfDataSaver.createPDFContent(text);
    }

    /**
     * @return
     */
    private ByteArrayInputStream getMacPictData() {
        MacPictGraphics2D g = new MacPictGraphics2D();
        JSeshTechRenderContext tmp = JSeshTechRenderContext.buildSimpleContext(g);
        JSeshRenderContext marginLessRenderContext = createEmbeddedRenderContext();
        MDCView view = new ViewBuilder().buildView(text, marginLessRenderContext, tmp);        
        new ViewDrawer().draw(g, marginLessRenderContext, tmp, view);
        g.dispose();
        return new ByteArrayInputStream(g.getAsArray());
    }

    /**
     * @return
     */
    private BufferedImage getImageData() {
        MDCDrawingFacade facade = MDCDrawingFacade.builder(createEmbeddedRenderContext())
                .maxSize(maxBitmapWidth, maxBitmapHeight)
                .cadratHeight(rtfPreferences.cadratHeight())
                .build();
        return facade.createImage(text);
    }

    /**
     * @return
     */
    private ListOfTopItems getItemListData() {
        ListOfTopItems l = new ListOfTopItems();
        for (int i = 0; i < text.getNumberOfChildren(); i++) {
            l.add(text.getTopItemAt(i).deepCopy());
        }
        return l;
    }

    /**
     * @return
     */
    private String getStringData() {
        if (unicodeText) {
            MdCToUnicodeConverter converter = new MdCToUnicodeConverter();
            converter.setIncludeFormatControlChars(unicodeFormatControls);
            converter.setIncludeApproximations(unicodeApproximations);
            return converter.convertToPlainUnicode(text);
        }
        MdCModelWriter mdCModelWriter = new MdCModelWriter();
        return mdCModelWriter.toMdC(text, true);
    }

    /**
     * @return @throws IOException
     * @throws UnsupportedEncodingException
     */
    private ByteArrayInputStream getRtfData() throws IOException {
        ByteArrayInputStream result;

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        if (text.getNumberOfChildren() < 5000) {
            RTFExporter rtfExporter = new RTFExporter(jseshRenderContext, rtfPreferences);            
            rtfExporter.setRtfPreferences(rtfPreferences);
            rtfExporter.ExportModelTo(text, outputStream);
            result = new ByteArrayInputStream(outputStream.toByteArray());
        } else {
            String data = "{\\rtf1\\ansi\\ansicpg1252Jsesh : "
                    + "sorry, data too large for RTF cut and paste."
                    + " Please copy a smaller part of your text.\\par}";
            result = new ByteArrayInputStream(data.getBytes("US-ASCII"));
        }
        return result;
    }

    /**
     * Adapt the render context, mainly to remove margins.
     * @return
     */
    private JSeshRenderContext createEmbeddedRenderContext() {
        return this.jseshRenderContext.marginLessContext();
    }

    /**
     * @return Returns the rtfPreferences.
     */
    public RTFExportPreferences getRtfPreferences() {
        return rtfPreferences;
    }

    /**
     * @param rtfPreferences The rtfPreferences to set.
     */
    public void setRtfPreferences(RTFExportPreferences rtfPreferences) {
        this.rtfPreferences = rtfPreferences;
    }

}
