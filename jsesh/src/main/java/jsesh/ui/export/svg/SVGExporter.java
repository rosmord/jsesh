package jsesh.ui.export.svg;

import jsesh.ui.export.generic.ExportData;
import jsesh.ui.export.generic.AbstractGraphicalExporter;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.HeadlessException;
import java.awt.geom.Dimension2D;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.prefs.Preferences;

import javax.swing.JOptionPane;

import jsesh.render.draw.ConfigurableSignAnnotator;
import jsesh.render.draw.SignAnnotator;
import jsesh.render.draw.SvgSignAnnotationOptions;
import jsesh.ui.export.generic.SelectionExporter;
import jsesh.utils.preferences.JSeshPreferencesRoot;
import jsesh.utils.swing.FileSaveConfirmDialog;
import jsesh.resources.JSeshMessages;

import org.qenherkhopeshef.graphics.svg.SVGGraphics2D;
import org.qenherkhopeshef.graphics.svg.XMLUtils;
import org.qenherkhopeshef.swingUtils.portableFileDialog.FileOperationResult;

/// Export SVG files.
///
/// Besides the picture, the file can contain:
/// - the MdC of the exported text, in `<metadata><jsesh:mdc>…</jsesh:mdc></metadata>`
///   ([#setIncludeMdC(boolean)]);
/// - for each sign, a `<g>` group whose `data-jsesh-…` attributes are the
///   sign's annotations ([#setSignAnnotator(SignAnnotator)]); zones are
///   groups too, in which the groups of their signs are nested.
///
/// When used interactively ([#askUser(Component)]), the options are asked
/// after the file name, and saved in the preferences.
public class SVGExporter extends AbstractGraphicalExporter {

    /// Height of a cadrat in the exported SVG, in SVG user units.
    ///
    /// The default drawing scale makes a cadrat only 18 units high, which is
    /// too small for most SVG tools (limited coordinate precision, tiny
    /// default size). We use 1800 instead.
    public static final double CADRAT_HEIGHT = 1800;

    /// The namespace of JSesh's own elements in SVG files (used in `<metadata>`).
    public static final String JSESH_SVG_NAMESPACE = "https://jsesh.qenherkhopeshef.org/ns/svg";

    private static final String PREF_INCLUDE_MDC = "svg.includeMdC";
    private static final String PREF_CODE = "svg.annotate.code";
    private static final String PREF_SID = "svg.annotate.sid";
    private static final String PREF_ENDING = "svg.annotate.ending";
    private static final String PREF_GRAMMAR = "svg.annotate.grammar";
    private static final String PREF_ZONE = "svg.annotate.zone";
    private static final String PREF_MODIFIERS = "svg.annotate.modifiers";

    private File exportFile;

    private Component frame;

    private Dimension2D scaledDimension;

    /// Should the MdC of the exported text be included?
    private boolean includeMdC = true;

    /// The options used to build the annotator (kept for the options dialog).
    private SvgSignAnnotationOptions annotationOptions = SvgSignAnnotationOptions.DEFAULT;

    /// Annotations for signs; null for none.
    private SignAnnotator signAnnotator = new ConfigurableSignAnnotator(SvgSignAnnotationOptions.DEFAULT);

    /// The MdC to put in the metadata for the current export, or null.
    private String currentMdC;

    /// Creates an exporter with the default options (MdC included, code and
    /// sign id of each sign). Use [#initFromPreferences()] to use the user's
    /// choices.
    ///
    /// @param frame the parent of dialogs (may be null).
    public SVGExporter(final Component frame) {
        super("svg", JSeshMessages.getString("SVGExporter.description"));
        this.frame = frame;
    }

    @Override
    public void export(ExportData exportData) {
        try {
            double standardHeight = exportData.getRenderContext().jseshStyle()
                    .geometry().standardSignHeight();
            exportData.setScale(CADRAT_HEIGHT / standardHeight);
            currentMdC = includeMdC ? exportData.getExportedMdC() : null;
            SelectionExporter selectionExporter = new SelectionExporter(
                    exportData, this);
            selectionExporter.setClearBeforeDrawing(false);
            selectionExporter.setSignAnnotator(signAnnotator);
            selectionExporter.exportSelection();
        } catch (HeadlessException e1) {
            throw new RuntimeException(e1);
        } catch (IOException e1) {
            FileSaveConfirmDialog.showCantOpenDialog(frame);
        } finally {
            currentMdC = null;
        }
    }

    /// Asks for the file name, then for the SVG options.
    @Override
    public FileOperationResult askUser(Component frame) {
        FileOperationResult result = super.askUser(frame);
        if (result == FileOperationResult.OK) {
            initFromPreferences();
            SVGOptionPanel panel = new SVGOptionPanel(frame, this);
            if (panel.askAndSet() == JOptionPane.OK_OPTION) {
                savePreferences();
            } else {
                result = FileOperationResult.CANCEL;
            }
        }
        return result;
    }

    /*
     * (non-Javadoc)
     * 
     * @see jsesh.ui.editorSoftware.PagedExporter#getOptionsTitle()
     */
    protected String getOptionsTitle() {
        return "type".toUpperCase(Locale.ENGLISH) + " options";
    }

    @Override
    public void setDimension(Dimension2D scaledDimensions) {
        this.scaledDimension = scaledDimensions;
    }

    @Override
    public Graphics2D buildGraphics()
            throws IOException {
        SVGGraphics2D g = new SVGGraphics2D(getExportFile(), scaledDimension);
        if (currentMdC != null) {
            g.declareNamespace("jsesh", JSESH_SVG_NAMESPACE);
            g.addMetadata("<jsesh:mdc>" + XMLUtils.escapeText(currentMdC) + "</jsesh:mdc>");
        }
        return g;
    }

    public void writeGraphics() throws IOException {
        // NO OP.
    }

    @Override
    public void newPage() throws IOException {
        // NO OP.
    }

    /// Is the MdC of the exported text written in the file's metadata?
    public boolean isIncludeMdC() {
        return includeMdC;
    }

    /// Chooses if the MdC of the exported text is written in the file's
    /// metadata (true by default).
    public void setIncludeMdC(boolean includeMdC) {
        this.includeMdC = includeMdC;
    }

    /// The annotator used for signs, or null.
    public SignAnnotator getSignAnnotator() {
        return signAnnotator;
    }

    /// Sets the annotator used for signs; null for no sign groups at all.
    ///
    /// Embedding programs can pass their own [SignAnnotator]. For JSesh's
    /// own options, see [#setAnnotationOptions(SvgSignAnnotationOptions)].
    public void setSignAnnotator(SignAnnotator signAnnotator) {
        this.signAnnotator = signAnnotator;
    }

    /// The options last passed to [#setAnnotationOptions(SvgSignAnnotationOptions)].
    public SvgSignAnnotationOptions getAnnotationOptions() {
        return annotationOptions;
    }

    /// Uses JSesh's annotator, with the given options.
    ///
    /// @param options what to export for each sign.
    /// @throws IllegalArgumentException if the list of modifiers is incorrect.
    public void setAnnotationOptions(SvgSignAnnotationOptions options) {
        SignAnnotator annotator = options.isEmpty() ? null : new ConfigurableSignAnnotator(options);
        this.annotationOptions = options;
        this.signAnnotator = annotator;
    }

    /// Reads the options from the user's preferences.
    ///
    /// An incorrect list of modifiers (which shouldn't happen, as it's
    /// checked before being saved) is ignored.
    public final void initFromPreferences() {
        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        includeMdC = prefs.getBoolean(PREF_INCLUDE_MDC, true);
        SvgSignAnnotationOptions def = SvgSignAnnotationOptions.DEFAULT;
        String modifiers = prefs.get(PREF_MODIFIERS, def.exportedModifiers());
        if (ConfigurableSignAnnotator.checkModifierList(modifiers) != null) {
            modifiers = "";
        }
        setAnnotationOptions(new SvgSignAnnotationOptions(
                prefs.getBoolean(PREF_CODE, def.code()),
                prefs.getBoolean(PREF_SID, def.sid()),
                prefs.getBoolean(PREF_ENDING, def.ending()),
                prefs.getBoolean(PREF_GRAMMAR, def.grammar()),
                prefs.getBoolean(PREF_ZONE, def.zone()),
                modifiers));
    }

    /// Saves the options in the user's preferences.
    public void savePreferences() {
        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        prefs.putBoolean(PREF_INCLUDE_MDC, includeMdC);
        prefs.putBoolean(PREF_CODE, annotationOptions.code());
        prefs.putBoolean(PREF_SID, annotationOptions.sid());
        prefs.putBoolean(PREF_ENDING, annotationOptions.ending());
        prefs.putBoolean(PREF_GRAMMAR, annotationOptions.grammar());
        prefs.putBoolean(PREF_ZONE, annotationOptions.zone());
        prefs.put(PREF_MODIFIERS, annotationOptions.exportedModifiers());
    }
}
