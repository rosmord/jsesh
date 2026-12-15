/*
Copyright Serge Rosmorduc
contributor(s) : Serge J. P. Thomas for the fonts
serge.rosmorduc@qenherkhopeshef.org

This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

This software is governed by the CeCILL license under French law and
abiding by the rules of distribution of free software.  You can  use, 
modify and/ or redistribute the software under the terms of the CeCILL
license as circulated by CEA, CNRS and INRIA at the following URL
"http://www.cecill.info". 

As a counterpart to the access to the source code and  rights to copy,
modify and redistribute granted by the license, users are provided only
with a limited warranty  and the software's author,  the holder of the
economic rights,  and the successive licensors  have only  limited
liability. 

In this respect, the user's attention is drawn to the risks associated
with loading,  using,  modifying and/or developing or reproducing the
software by the user in light of its specific status of free software,
that may mean  that it is complicated to manipulate,  and  that  also
therefore means  that it is reserved for developers  and  experienced
professionals having in-depth computer knowledge. Users are therefore
encouraged to load and test the software's suitability as regards their
requirements in conditions enabling the security of their systems and/or 
data to be ensured and,  more generally, to use and operate it in the 
same conditions as regards security. 

The fact that you are presently reading this means that you have had
knowledge of the CeCILL license and that you accept its terms.
 */
package jsesh.appli;

import java.awt.Component;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.filechooser.FileFilter;

import org.qenherkhopeshef.swingUtils.portableFileDialog.FileExtensionFilter;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.DefaultApplicationModel;
import jhd.applicationframework.app.MenuBuilder;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.app.AboutAction;
import jhd.applicationframework.app.action.app.OpenApplicationFileAction;
import jhd.applicationframework.app.action.edit.ClearSelectionAction;
import jhd.applicationframework.app.action.edit.CopyAction;
import jhd.applicationframework.app.action.edit.CutAction;
import jhd.applicationframework.app.action.edit.DeleteAction;
import jhd.applicationframework.app.action.edit.DuplicateAction;
import jhd.applicationframework.app.action.edit.PasteAction;
import jhd.applicationframework.app.action.edit.SelectAllAction;
import jhd.applicationframework.app.osx.ActiveViewAwareApplication;
import jhd.applicationframework.gui.URIChooser;
import jhd.applicationframework.gui.filechooser.ExtensionFileFilter;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.JSeshApplicationActionsID;
import jsesh.appli.actions.application.JSeshAboutAction;
import jsesh.appli.actions.application.JSeshApplicationPreferenceAction;
import jsesh.appli.actions.edit.AddToGlossaryAction;
import jsesh.appli.actions.edit.FindAction;
import jsesh.appli.actions.edit.FindCommandAction;
import jsesh.appli.actions.edit.FindInFolderAction;
import jsesh.appli.actions.edit.FindNextAction;
import jsesh.appli.actions.edit.InsertNextLineNumberAction;
import jsesh.appli.actions.edit.InsertShortTextAction;
import jsesh.appli.actions.edit.JSeshClearSelectionAction;
import jsesh.appli.actions.edit.JSeshSelectAllAction;
import jsesh.appli.actions.edit.NumberSignsAction;
import jsesh.appli.actions.edit.RemoveSignIdsAction;
import jsesh.appli.actions.edit.SelectCopyPasteConfigurationAction;
import jsesh.appli.actions.file.DocumentResourcesAction;
import jsesh.appli.actions.file.DocumentSettingsAction;
import jsesh.appli.actions.file.ExportAgainAction;
import jsesh.appli.actions.file.ExportAsBitmapAction;
import jsesh.appli.actions.file.ExportAsHTMLAction;
import jsesh.appli.actions.file.ExportAsPDFAction;
import jsesh.appli.actions.file.ExportAsRTFAction;
import jsesh.appli.actions.file.ExportDialogAction;
import jsesh.appli.actions.file.ExportEmbeddedSignsAction;
import jsesh.appli.actions.file.ExportFormat;
import jsesh.appli.actions.file.ExportPicturesAction;
import jsesh.appli.actions.file.ExportTextLibraryAction;
import jsesh.appli.actions.file.GenericExportAction;
import jsesh.appli.actions.file.ImportNewSignAction;
import jsesh.appli.actions.file.ImportPDFAction;
import jsesh.appli.actions.file.ImportRTFAction;
import jsesh.appli.actions.file.NewFromTemplateAction;
import jsesh.appli.actions.file.QuickPDFExportAction;
import jsesh.appli.actions.file.QuickPDFSelectExportFolderAction;
import jsesh.appli.actions.file.TextLibraryAction;
import jsesh.appli.actions.generic.ViewOpenerWorker;
import jsesh.appli.actions.help.JSeshHelpAction;
import jsesh.appli.actions.help.JSeshTutorialsAction;
import jsesh.appli.actions.help.MenuChangesAction;
import jsesh.appli.actions.text.AddEmbeddedSignAction;
import jsesh.appli.actions.text.EditGroupAction;
import jsesh.appli.actions.text.EditMarginNoteAction;
import jsesh.appli.actions.text.EditPictureAction;
import jsesh.appli.actions.text.EditZoneAction;
import jsesh.appli.actions.text.InsertElementAction;
import jsesh.appli.actions.text.InsertMarginNoteAction;
import jsesh.appli.actions.text.InsertPictureAction;
import jsesh.appli.actions.text.InsertRunningAnnotationAction;
import jsesh.appli.actions.text.InsertZoneWithOptionsAction;
import jsesh.appli.actions.text.ReplacePictureAction;
import jsesh.appli.actions.text.ToggleCartoucheFillAction;
import jsesh.appli.actions.text.SetCartoucheHwtSquareAction;
import jsesh.appli.actions.text.ToggleCartoucheKernAction;
import jsesh.appli.actions.view.ToggleToolbarAction;
import jsesh.appli.actions.view.ZoomAction;
import jsesh.appli.actions.windows.ToggleGlossaryEditorAction;
import jsesh.appli.actions.windows.ToggleGlyphPaletteAction;
import jsesh.appli.constants.AdditionalSymbols;
import jsesh.appli.constants.ExportType;
import jsesh.appli.documentview.DocumentToolBar;
import jsesh.appli.documentview.EditorContextMenu;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.documentview.JSeshViewComponent;
import jsesh.appli.filechooser.QenherkhURIChooser;
import jsesh.appli.preferences.application.model.ExportPreferences;
import jsesh.appli.preferences.application.model.FontInfo;
import jsesh.appli.preferences.application.ui.ApplicationPreferencesPresenter;
import jsesh.appli.utils.WindowsHelper;
import jsesh.defaults.HieroglyphResources;
import jsesh.defaults.UserFontDirectoryManager;
import jsesh.glossary.GlossaryManager;
import jsesh.model.HieroglyphicText;
import jsesh.model.Kerning;
import jsesh.model.constants.SymbolCodes;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.draw.MDCIconFactory;
import jsesh.search.clientApi.CorpusSearchHit;
import jsesh.sharedvocabulary.KerningAxis;
import jsesh.ui.clipboard.MDCClipboardPreferences;
import jsesh.ui.clipboard.MDCModelTransferable;
import jsesh.ui.editor.MDCModelTransferableBroker;
import jsesh.ui.export.emf.EMFExporter;
import jsesh.ui.export.eps.EPSExporter;
import jsesh.ui.export.html.HTMLExporter;
import jsesh.ui.export.macpict.MacPictExporter;
import jsesh.ui.export.pdfExport.PDFExportPreferences;
import jsesh.ui.export.rtf.RTFExportPreferences;
import jsesh.ui.export.svg.SVGExporter;
import jsesh.ui.export.wmf.WMFExporter;

/**
 * JHotdraw-specific model for the application.
 * <p>
 * We have decided not to follow Apple guidelines for the "no-document" window,
 * that is, Only the menus relevant to document creation are proposed there.
 * </p>
 * TODO for Windows (check for mac) : ensure that the palette is correctly
 * displayed, in sync with its menu.
 *
 * TODO check consistency and file export system in particular. TODO before
 *
 * LATER....
 *
 * TODO decide something about drawingspecifications, mutability, etc...
 * currently it's too complex and not coherent. Use a builder of the complex
 * immutable objects, as the current copy/change system might be expansive in
 * some cases.
 *
 * Improve the import sign dialog... the "ok" button is misleading.
 *
 * TODO improve the hieroglyphic menu system... should use a regular button, not
 * a bad-looking out-of-place toolbar (may wait a little)
 *
 * TODO after release : fix the import/export/file reading to use proper threads
 * and display... prevent actions in the JMDCEditor widget when not in the EDT.
 *
 * TODO check uses of JFileChooser, and replace when needed by
 * PortableFileDialog (in particular in exports).
 *
 * Add to the "text menu" : center vertically/horizontally (will insert stuff
 * around sign)
 *
 * @author Serge Rosmorduc
 *
 */
@SuppressWarnings("serial")
public class JSeshApplicationModel extends DefaultApplicationModel<JSeshView> implements JSeshFrontEnd {

    // View and Help Menu. Tools (insert new Sign ?)
    /**
     * Prefix for action names which insert a symbol with a SymbolCode. Should
     * move in some other class.
     */
    public static final String INSERT_CODE = "INSERT_CODE_";

    /**
     * Some actions require a knowledge of the application...
     */
    private ActiveViewAwareApplication<JSeshView> application;

    /**
     * Everything which is a) application-level and b) non specific to JHotdraw
     * is delegated to {@link JSeshApplicationCore}.
     */
    private final JSeshApplicationCore jseshApplicationCore;

    /**
     * Deals with copy/paste. Needs to know the current view to work correctly.
     */
    private final MyTransferableBroker transferableBroker = new MyTransferableBroker();

    private boolean canOpenNewView = true;

    public JSeshApplicationModel(HieroglyphResources hieroglyphResources, UserFontDirectoryManager userFontDirectoryManager, GlossaryManager glossaryManager, MDCIconFactory mdcIconFactory) {
        this.jseshApplicationCore = new JSeshApplicationCore(hieroglyphResources, userFontDirectoryManager, glossaryManager, mdcIconFactory);
        this.jseshApplicationCore.setFrontEnd(this);
    }

    @Override
    public void initApplication(Application<JSeshView> a) {
        super.initApplication(a);
        this.application = (ActiveViewAwareApplication<JSeshView>) a;
        this.application.initSecondaryWindow(jseshApplicationCore.palettePresenter().getDialog());
        this.application.initSecondaryWindow(jseshApplicationCore.corpusSearchDialog());
    }


    @Override
    public void initView(Application<JSeshView> a, JSeshView v) {
        super.initView(a, v);
        JSeshView jSeshView = v;
        jSeshView.initWithResources(jseshApplicationCore);
        // TODO: the following should be handled by initWithResources.
        // TODO: Which means moving the corresponding data to JSeshApplicationBase.
        jSeshView.setMDCModelTransferableBroker(transferableBroker); // Might be performed by initWithResources
        // Export as JPEG or PNG is no longer in the menus (see File ▸ Export…),
        // but keeps its shortcut.
        bindShortcutInWindow(a, v, ExportAsBitmapAction.ID);
        // Right-click opens a context menu; Shift-click extends the selection.
        jSeshView.getEditor().setContextMenuProvider(new EditorContextMenu(a, v));
        // Double-clicking a picture edits it, as Group ▸ Edit Picture does.
        Action editPicture = a.getActionMap(v).get(EditPictureAction.ID);
        jSeshView.getEditor().setPictureActivationHandler(editor -> editPicture
                .actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, EditPictureAction.ID)));
        // The toolbar (View ▸ Toolbar).
        JSeshViewComponent<?> component = jSeshView.getViewComponent();
        ActionMap viewActions = a.getActionMap(v);
        DocumentToolBar.install(component.getEditingToolBar(), component.getLayoutToolBar(), viewActions, jSeshView.getEditor());
        component.setToolBarVisible(jseshApplicationCore.isToolBarVisible());
        if (viewActions.get(ToggleToolbarAction.ID) instanceof ToggleToolbarAction toggle) {
            toggle.updateState();
        }
    }

    /// Makes the shortcut of an action work in the window of a view, for an
    /// action which is not in the menus (the shortcut of a menu item only works
    /// through the menu).
    ///
    /// @param a        the application.
    /// @param v        the view.
    /// @param actionID the id of the action, in the action map of the view.
    private static void bindShortcutInWindow(Application a, View v, String actionID) {
        Action action = a.getActionMap(v).get(actionID);
        if (action == null || !(action.getValue(Action.ACCELERATOR_KEY) instanceof KeyStroke key)) {
            return;
        }
        JComponent component = v.getComponent();
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, actionID);
        component.getActionMap().put(actionID, action);
    }

    /*
     * Note that createActionMap is in the application model and not in the view
     * model, because for Mac OS X, all actions are supposed to be created, even
     * if there is no view.
     * 
     * <p> We don't follow this exactly. Currently, some actions are fetched
     * from our editor object, which doesn't follow the JHotdraw framework.
     * Anyway, if we want to respect the system, we will need to create an
     * action factory for the JMDCEditor object. The action factory will be able
     * to create actions for both an existing editor and a null one. </p>
     * (non-Javadoc)
     * 
     * @see jhd.applicationframework.app.DefaultApplicationModel#createActionMap(org.
     * jhotdraw_7_4_1.app.Application, jhd.applicationframework.app.View)
     */
    @Override
    public ActionMap createActionMap(Application<JSeshView> a, JSeshView v) {
        //JMDCEditor editor = null;
        JSeshView jseshView = v;
        /*if (jseshView != null) {
            editor = jseshView.getEditor();
        }*/

        ActionMap map = super.createActionMap(a, v);

        if (v == null) {
            // Application-level actions
            // Only on mac ?
            map.put(OpenApplicationFileAction.ID,
                    new OpenApplicationFileAction(a));
            map.put(JSeshApplicationPreferenceAction.ID,
                    new JSeshApplicationPreferenceAction(a));
            map.put(AboutAction.ID, new JSeshAboutAction(a));
            map.put(ImportPDFAction.ID, new ImportPDFAction(a));
            map.put(ImportRTFAction.ID, new ImportRTFAction(a));
            map.put(ImportNewSignAction.ID, new ImportNewSignAction(a));
            map.put(ExportTextLibraryAction.ID, new ExportTextLibraryAction(a));
            map.put(TextLibraryAction.ID, new TextLibraryAction(a));
            map.put(NewFromTemplateAction.ID, new NewFromTemplateAction(a));
            map.put(JSeshHelpAction.ID, new JSeshHelpAction(a));
            map.put(JSeshTutorialsAction.ID, new JSeshTutorialsAction(a));
            map.put(MenuChangesAction.ID, new MenuChangesAction(a));
            // Corpus search...
            map.put(FindInFolderAction.ID,
                    new FindInFolderAction((ActiveViewAwareApplication<JSeshView>) a));

            map.put(ToggleGlyphPaletteAction.ID, new ToggleGlyphPaletteAction(a,
                    jseshApplicationCore.palettePresenter().getDialog(), null));

            Action glossaryEditorAction = new ToggleGlossaryEditorAction(a);

            map.put(ToggleGlossaryEditorAction.ID, glossaryEditorAction);

            map.remove(DuplicateAction.ID);
            map.remove(DeleteAction.ID);
            map.remove(CopyAction.ID);
            map.remove(CutAction.ID);
            map.remove(PasteAction.ID);

            map.remove(SelectAllAction.ID);
            map.remove(ClearSelectionAction.ID);
            // Find is application-level (because form is shared).

            map.put(FindAction.ID, new FindAction(a));

        } else {
            // Note : many actions are in fact defined in the MDCEditor
            // object itself.
            // View level actions
            map.put(SelectAllAction.ID, new JSeshSelectAllAction(a, jseshView));
            map.put(ClearSelectionAction.ID, new JSeshClearSelectionAction(a, jseshView));
            map.put(FindNextAction.ID, new FindNextAction(a, v));
            map.put(ExportAsBitmapAction.ID, new ExportAsBitmapAction(a, v));
            map.put(JSeshApplicationActionsID.EXPORT_WMF,
                    new GenericExportAction(a, jseshView, new WMFExporter(),
                            JSeshApplicationActionsID.EXPORT_WMF));

            map.put(JSeshApplicationActionsID.EXPORT_EMF,
                    new GenericExportAction(a, jseshView, new EMFExporter(a.getComponent()),
                            JSeshApplicationActionsID.EXPORT_EMF));

            map.put(JSeshApplicationActionsID.EXPORT_MACPICT,
                    new GenericExportAction(a, jseshView,
                            new MacPictExporter(),
                            JSeshApplicationActionsID.EXPORT_MACPICT));

            map.put(JSeshApplicationActionsID.EXPORT_SVG,
                    new GenericExportAction(a, jseshView, new SVGExporter(a.getComponent()),
                            JSeshApplicationActionsID.EXPORT_SVG));

            map.put(JSeshApplicationActionsID.EXPORT_EPS,
                    new GenericExportAction(a, jseshView, new EPSExporter(a.getComponent()),
                            JSeshApplicationActionsID.EXPORT_EPS));

            map.put(ExportAsPDFAction.ID, new ExportAsPDFAction(a, jseshView));
            map.put(ExportAsRTFAction.ID, new ExportAsRTFAction(a, jseshView));
            map.put(ExportAsHTMLAction.ID, new ExportAsHTMLAction(a, jseshView));
            map.put(QuickPDFExportAction.ID, new QuickPDFExportAction(a,
                    jseshView));
            map.put(QuickPDFSelectExportFolderAction.ID,
                    new QuickPDFSelectExportFolderAction(a));
            map.put(ExportDialogAction.ID, new ExportDialogAction(a, v));
            map.put(ExportAgainAction.ID, new ExportAgainAction(a, v));
            map.put(DocumentSettingsAction.ID, new DocumentSettingsAction(a, v));
            map.put(DocumentResourcesAction.ID, new DocumentResourcesAction(a, v));
            map.put(FindCommandAction.ID, new FindCommandAction(a, v));
            map.put(ToggleToolbarAction.ID, new ToggleToolbarAction(a, v));
            map.put(ZoomAction.ZOOM_IN_ID, ZoomAction.zoomIn(a, v));
            map.put(ZoomAction.ZOOM_OUT_ID, ZoomAction.zoomOut(a, v));
            map.put(ZoomAction.ACTUAL_SIZE_ID, ZoomAction.actualSize(a, v));

            map.put(AddToGlossaryAction.ID, new AddToGlossaryAction(a, jseshView, jseshApplicationCore.getMdcIconFactory()));
            map.put(NumberSignsAction.ID, new NumberSignsAction(a, jseshView));
            map.put(RemoveSignIdsAction.ID, new RemoveSignIdsAction(a, jseshView));
            map.put(InsertShortTextAction.ID, new InsertShortTextAction(a, v));
            map.put(InsertNextLineNumberAction.ID, new InsertNextLineNumberAction(a, v));

            for (SelectCopyPasteConfigurationAction action : SelectCopyPasteConfigurationAction
                    .buildActions(a, jseshView)) {
                map.put(action.getID(), action);
            }

            map.put(EditGroupAction.ID, new EditGroupAction(a, v));
            map.put(AddEmbeddedSignAction.ID, new AddEmbeddedSignAction(a, v));
            map.put(ExportEmbeddedSignsAction.ID, new ExportEmbeddedSignsAction(a, v));
            map.put(InsertZoneWithOptionsAction.ID, new InsertZoneWithOptionsAction(a, v));
            map.put(InsertMarginNoteAction.ID, new InsertMarginNoteAction(a, v));
            map.put(InsertPictureAction.ID, new InsertPictureAction(a, v));
            map.put(EditPictureAction.ID, new EditPictureAction(a, v));
            map.put(ReplacePictureAction.ID, new ReplacePictureAction(a, v));
            map.put(ExportPicturesAction.ID, new ExportPicturesAction(a, v));
            map.put(InsertRunningAnnotationAction.HAPLOGRAPHY_ID,
                    InsertRunningAnnotationAction.haplography(a, v));
            map.put(InsertRunningAnnotationAction.LACUNA_ID, InsertRunningAnnotationAction.lacuna(a, v));
            map.put(EditZoneAction.ID, new EditZoneAction(a, v));
            map.put(EditMarginNoteAction.ID, new EditMarginNoteAction(a, v));
            map.put(ToggleCartoucheFillAction.ID, new ToggleCartoucheFillAction(a, v));
            map.put(ToggleCartoucheKernAction.ID, new ToggleCartoucheKernAction(a, v));
            for (int percent : SetCartoucheHwtSquareAction.PRESETS) {
                map.put(SetCartoucheHwtSquareAction.idFor(percent), new SetCartoucheHwtSquareAction(a, v, percent));
            }
            map.put(SetCartoucheHwtSquareAction.CUSTOM_ID, new SetCartoucheHwtSquareAction(a, v, -1));

            map.remove(DuplicateAction.ID);

            addInsertAction(map, a, v,
                    JSeshApplicationActionsID.INSERT_FULL_SHADING,
                    SymbolCodes.FULLSHADE);
            addInsertAction(map, a, v,
                    JSeshApplicationActionsID.INSERT_HORIZONTAL_SHADING,
                    SymbolCodes.HORIZONTALSHADE);
            addInsertAction(map, a, v,
                    JSeshApplicationActionsID.INSERT_VERTICAL_SHADING,
                    SymbolCodes.VERTICALSHADE);
            addInsertAction(map, a, v,
                    JSeshApplicationActionsID.INSERT_QUARTER_SHADING,
                    SymbolCodes.QUATERSHADE);

            map.put(JSeshApplicationActionsID.INSERT_HORIZONTAL_KERNING,
                    new InsertElementAction(a, v, JSeshApplicationActionsID.INSERT_HORIZONTAL_KERNING,
                            new Kerning(KerningAxis.HORIZONTAL)));
            map.put(JSeshApplicationActionsID.INSERT_VERTICAL_KERNING,
                    new InsertElementAction(a, v, JSeshApplicationActionsID.INSERT_VERTICAL_KERNING,
                            new Kerning(KerningAxis.VERTICAL)));

            // Ecdotic signs. Codes from 100 to 113.
            for (int i = 100; i <= 113; i++) {
                map.put(INSERT_CODE + i, InsertElementAction
                        .buildInsertElementActionWithIcon(a, jseshView,
                                INSERT_CODE + i, i, iconFactory()));
            }
            for (String s : AdditionalSymbols.ARROWS) {
                map.put(INSERT_CODE + s, InsertElementAction.buildInsertElementActionWithIcon(a, jseshView, s, iconFactory()));
            }
        }
        return map;
    }

    @Override
    protected MenuBuilder<JSeshView> createMenuBuilder() {
        return new JSeshMenuBuilder();
    }

    private void addInsertAction(ActionMap map, Application<JSeshView> a, JSeshView jseshView,
            String id, int code) {
        map.put(id, new InsertElementAction(a, jseshView, id, code, iconFactory()));
    }

    @Override
    public URIChooser createOpenChooser(Application<JSeshView> a, JSeshView v) {
        QenherkhURIChooser chooser = new QenherkhURIChooser();
        String description = BundleHelper.getInstance().getLabel(
                "file.glyphFile.text");
        String pdfDescription = BundleHelper.getInstance().getLabel(
                "file.pdfFile.text");
        chooser.setOpenFileFilters(
                new FileFilter[] {
                        new FileExtensionFilter(new String[] { "pdf" }, pdfDescription),
                        new FileExtensionFilter(new String[] { "gly", "hie", "GLY" }, description)
                });
        return chooser;
    }

    @Override
    public URIChooser createSaveChooser(Application<JSeshView> a, JSeshView v) {
        // fix the following later...
        String pdfDescription = BundleHelper.getInstance().getLabel(
                "file.pdfFile.text");

        String description = BundleHelper.getInstance().getLabel(
                "file.glyphFile.text");
        QenherkhURIChooser chooser = new QenherkhURIChooser();
        chooser.setAllowedSaveExtensions(new String[] { "gly" });
        chooser.setSelectedURI(v.getURI());
        chooser.setCloseFileFilters(new FileFilter[] {
                new ExtensionFileFilter(description, "gly"),
                new FileExtensionFilter(new String[] { "pdf" }, pdfDescription)
        });
        return chooser;
    }

    @Override
    public void insertCodeInActiveDocument(String code) {
        JSeshView currentView = application.getActiveView();
        if (currentView != null) {
            currentView.core().insertCode(code);
        }
    }

    /**
     * @param exportType
     * @see
     *      jsesh.appli.JSeshApplicationCore#selectCopyPasteConfiguration(ExportType)
     */
    public void selectCopyPasteConfiguration(ExportType exportType) {
        jseshApplicationCore.selectCopyPasteConfiguration(exportType);
    }

    public File getCurrentDirectory() {
        return jseshApplicationCore.getCurrentDirectory();
    }

    public void setCurrentDirectory(File directory) {
        if (!directory.isDirectory()) {
            throw new RuntimeException("Bug : " + directory.getAbsolutePath()
                    + " should be a directory");
        }
        jseshApplicationCore.setCurrentDirectory(directory);
    }

    public PDFExportPreferences getPDFExportPreferences() {
        return jseshApplicationCore.getPDFExportPreferences();
    }

    public RTFExportPreferences getRTFExportPreferences(ExportType exportType) {
        return jseshApplicationCore.getRTFExportPreferences(exportType);
    }

    public HTMLExporter getHTMLExporter() {
        return jseshApplicationCore.getHTMLExporter();
    }

    public File getQuickPDFExportFolder() {
        return jseshApplicationCore.getQuickPDFExportFolder();
    }

    public void setQuickPDFExportFolder(File folder) {
        jseshApplicationCore.setQuickPDFExportFolder(folder);
    }

    /// Name of the property fired when the format of the last export changes.
    public static final String LAST_EXPORT_FORMAT_PROPERTY = "lastExportFormat";

    /// The format of the last export done with the Export dialog.
    ///
    /// @return the format, or nothing if no export was done yet.
    public Optional<ExportFormat> getLastExportFormat() {
        return ExportFormat.fromName(jseshApplicationCore.getLastExportFormat());
    }

    /// Remembers the format of the last export (it's saved with the
    /// preferences), and tells the listeners of
    /// [#LAST_EXPORT_FORMAT_PROPERTY].
    ///
    /// @param format the format.
    public void setLastExportFormat(ExportFormat format) {
        ExportFormat old = getLastExportFormat().orElse(null);
        jseshApplicationCore.setLastExportFormat(format.name());
        firePropertyChange(LAST_EXPORT_FORMAT_PROPERTY, old, format);
    }

    @Override
    public void setMessage(String string) {
        JSeshView view = application.getActiveView();
        if (view != null) {
            view.setMessage(string);
        }
    }

    /**
     * Display the preferences dialog.
     */
    public void showPreferencesEditor() {
        ApplicationPreferencesPresenter applicationPreferencesPresenter = new ApplicationPreferencesPresenter();
        Component parentComponent = null;
        JSeshView activeView = application.getActiveView();
        if (activeView != null) {
            parentComponent = activeView.getComponent();
        }
        applicationPreferencesPresenter.loadPreferences(this);
        if (applicationPreferencesPresenter.showDialog(parentComponent) == JOptionPane.OK_OPTION) {
            applicationPreferencesPresenter.updatePreferences(this);
        }
    }

    public FontInfo getFontInfo() {
        return jseshApplicationCore.getFontInfo();
    }

    /**
     * Change the fonts used by JSesh.
     *
     * @param fontInfo
     */
    public void setFontInfo(FontInfo fontInfo) {
        jseshApplicationCore.setFontInfo(fontInfo);
        for (JSeshView view : application.views()) {
            view.setFontInfo(fontInfo);
        }
    }

    public MDCClipboardPreferences getClipboardPreferences() {
        return jseshApplicationCore.getClipboardPreferences();
    }

    public void setClipboardPreferences(MDCClipboardPreferences prefs) {
        jseshApplicationCore.setClipboardPreferences(prefs);
    }

    /**
     * Returns a copy of the current export preferences.
     *
     * @return
     */
    public ExportPreferences getExportPreferences() {
        return jseshApplicationCore.getExportPreferences();
    }

    public void setExportPreferences(ExportPreferences exportPreferences) {
        jseshApplicationCore.setExportPreferences(exportPreferences);
    }

    @Override
    public void destroyApplication(Application a) {
        jseshApplicationCore.palettePresenter().getDialog().savePreferences();
        jseshApplicationCore.savePreferences();
    }

    private class MyTransferableBroker implements MDCModelTransferableBroker {

        @Override
        public MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext) {
            // Plain text follows the preferences (MdC or Unicode)...
            return buildTransferable(top, renderContext,
                    getClipboardPreferences().getTransferDataFlavors())
                    .withUnicodeText(getClipboardPreferences().isUnicodeText())
                    .withUnicodeFormatControls(getClipboardPreferences().isUnicodeFormatControls())
                    .withUnicodeApproximations(getClipboardPreferences().isUnicodeApproximations());
        }

        @Override
        public boolean isUnicodeApproximationsWanted() {
            return getClipboardPreferences().isUnicodeApproximations();
        }

        @Override
        public MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext,
                DataFlavor[] dataFlavors) {

            RTFExportPreferences rtfExportPreferences = jseshApplicationCore.getCurrentRTFPreferences();
            MDCModelTransferable result = new MDCModelTransferable(dataFlavors, top, rtfExportPreferences,
                    renderContext);            
            return result;
        }
    }

    /**
     * Display the corpus search hit.
     * <p>
     * Opening (or reusing) a document window is JHotdraw-specific, hence the
     * core delegates this to us through {@link JSeshFrontEnd}.
     *
     * @param hit
     */
    @Override
    public void showCorpusSearchHit(final CorpusSearchHit hit) {
        Path hitPath = hit.getFile();
        JSeshView selectedView = null;
        for (JSeshView view : application.views()) {
            if (view.getURI() == null) {
                continue; // We don't try (for the moment) to load the document
            } // in the existing view... it might contain unsaved data.
            Path viewPath = Paths.get(view.getURI());
            try {
                if (Files.isSameFile(viewPath, hitPath)) {
                    System.out.println("FOUND " + viewPath);
                    selectedView = view;
                }
            } catch (IOException e) {
                e.printStackTrace(); // Don't stop for this, but display just in case.
            }
        }
        if (selectedView == null) {
            if (canOpenNewView) { // Else, nothing... do it later.
                canOpenNewView = false;
                JSeshView newView = application.createView();
                application.add(newView);
                newView.setEnabled(false);
                application.show(newView);
                application.setActiveView(newView);
                newView.execute(new ViewOpenerWorker(hit.getFile().toUri(), newView, application) {
                    // When the file is loaded, move to the correct position.
                    @Override
                    protected void done(Object value) {
                        try {
                            super.done(value);
                            newView.getEditor().setInsertPosition(hit.getPosition());
                        } finally {
                            canOpenNewView = true;
                        }
                    }
                });
            }
        } else {
            if (selectedView.isEnabled()) {
                selectedView.setEnabled(false);
                try {
                    application.show(selectedView);
                    WindowsHelper.toFront(selectedView);
                    selectedView.getEditor().setInsertPosition(hit.getPosition());
                } finally {
                    selectedView.setEnabled(true);
                }
            }
        }
    }


    /**
     * Access to the icon factory.
     * @return
     */
    private MDCIconFactory iconFactory() {
        return jseshApplicationCore.getMdcIconFactory();
    }

    /**
     * Returns the framework-independant core the application logic.
     * 
     * @return the jseshApplicationCore
     */
    public JSeshApplicationCore core() {
        return jseshApplicationCore;
    }

}
