package jsesh.ui.export.pdfExport;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import jsesh.render.style.JSeshStyle;
import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;

// TODO : use EXPORTDATA !!
// TODO : mix with PDFExporter to avoid code duplication.
// TODO : also mix with TopItemSimpleDrawer (which should be generalized) to factorize common code.
/**
 * This class is redundant with PDFExporter, and one of them should go.
 *
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 *
 */
public class PDFDataSaver {


    private JSeshRenderContext renderContext;    
    private PDFExportPreferences pdfExportPreferences;
    private double scale = 1.0;

    /**
     * Create a new {@link PDFDataSaver}.
     *
     * @param drawingSpecification the drawing specification this object will
     * use as a basis.
     * @param pdfExportPreferences pdf-specific preferences.
     *
     */
    public PDFDataSaver(JSeshRenderContext renderContext,
            PDFExportPreferences pdfExportPreferences) {
        this.renderContext = renderContext;
        this.pdfExportPreferences = pdfExportPreferences;        
    }

    /**
     * Export with default pdf preferences.
     *
     * @param drawingSpecification
     */
    public PDFDataSaver(JSeshRenderContext renderContext) {
        this(renderContext, new PDFExportPreferences());
    }

    /**
     * Set the scale applied to the whole picture (after drawingspecifications
     * have been used).
     *
     * @param scale
     */
    public void setScale(double scale) {
        this.scale = scale;
    }

    public double getScale() {
        return scale;
    }

    public ByteArrayInputStream createPDFContent(HieroglyphicText topItemList)
            throws IOException {
        ByteArrayOutputStream imageArray = new ByteArrayOutputStream();
        writeSinglePagePDF(imageArray, topItemList);
        return new ByteArrayInputStream(imageArray.toByteArray());
    }

    public void writeSinglePagePDF(OutputStream out, HieroglyphicText topItemList)
            throws IOException {
        // Dirty code which needs to be cleaned up.
        double margin = 1.0;
        JSeshStyle myDrawingSpecification = 
            PDFExportHelper.ensureCMYKColorSpace(this.renderContext.jseshStyle())            
            .geometry(geom ->
                geom
                    .leftMargin(margin * 0.5 / scale)
                    .topMargin(margin * 0.5 / scale)
                    .withoutPagination()
            ).build()
            ;

        JSeshRenderContext localRenderContext = new JSeshRenderContext(myDrawingSpecification, renderContext.hieroglyphShapeRepository(),
                renderContext.pictureSource());

        ViewBuilder builder = new ViewBuilder();
        MDCView view = builder.buildView(topItemList, localRenderContext, JSeshTechRenderContext.VECTOR_CONTEXT);

        PDFDocumentWriterAux documentWriterAux = new PDFDocumentWriterAux(
                pdfExportPreferences, out, margin + scale * view.getWidth(),
                margin + scale * view.getHeight(),
                PDFExportHelper.buildCommentText(myDrawingSpecification,
                        renderContext.hieroglyphShapeRepository(), topItemList));

        documentWriterAux.open();

        Graphics2D g = documentWriterAux.createGraphics();
        g.setFont(documentWriterAux.getFont());
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(0));
        ViewDrawer drawer = new ViewDrawer();
        drawer.setShadeAfter(false);
        drawer.draw(g, localRenderContext, JSeshTechRenderContext.VECTOR_CONTEXT, view);

        g.dispose();
        documentWriterAux.close();
    }
}
