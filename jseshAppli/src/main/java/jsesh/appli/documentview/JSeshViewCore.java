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
package jsesh.appli.documentview;

import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Locale;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.defaults.HieroglyphResources;
import jsesh.document.DocumentPreferences;
import jsesh.document.MDCDocument;
import jsesh.document.MdCSearchQuery;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.EmbeddedPictureListChangedEvent;
import jsesh.document.pictures.PictureRepository;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.document.embeddedsigns.EmbeddedSignListChangedEvent;
import jsesh.document.embeddedsigns.EmbeddedSignPossibilityRepository;
import jsesh.document.embeddedsigns.EmbeddedSignShapeRepository;
import jsesh.glyphs.fonts.CompositeHieroglyphShapeRepository;
import jsesh.document.caret.MDCCaret;
import jsesh.document.events.TextEvent;
import jsesh.appli.actions.BundleHelper;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.InputMode;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.MDCModelEditionAdapter;
import jsesh.ui.editor.TypingListener;
import jsesh.glyphs.signdata.HieroglyphFamily;
import jsesh.glyphs.signpicture.HieroglyphIconBuilder;
import jsesh.ui.export.generic.ExportData;
import jsesh.appli.actions.edit.OpenHieroglyphicMenuAction;
import jsesh.appli.preferences.JSeshStyleHelper;
import jsesh.appli.preferences.application.model.FontInfo;
import jsesh.model.MDCPosition;
import jsesh.model.HieroglyphicText;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.operations.ModelOperation;
import jsesh.render.context.JSeshRenderContext;
import com.formdev.flatlaf.util.UIScale;
import jsesh.render.draw.MDCIconFactory;
import jsesh.render.style.JSeshStyle;
import jsesh.resources.JSeshMessages;
import jsesh.sharedvocabulary.LineAlignment;
import jsesh.ui.palette.HieroglyphFamilyHelper;
import jsesh.ui.widgets.hieroglyphicMenu.HieroglyphicMenu;
import jsesh.ui.widgets.hieroglyphicMenu.HieroglyphicMenuListener;

/**
 * An abstract (more or less framework-agnostic) representation of an editing
 * session of a JSesh document. It might be better to merge it with JSeshView.
 *
 * @author rosmord
 */
public final class JSeshViewCore {
    private static final Logger LOGGER = System.getLogger(JSeshViewCore.class.getName());

    /**
     * Predefined zoom factors for the zoom combo box.
     */
    private static final int[] ZOOMFACTORS = new int[] { 25, 50, 75, 100, 112, 128, 150, 200, 300, 400,
            600, 800, 1600, 3200, 6400, 12800 };

    /**
     * The main graphical component.
     */
    private final JSeshViewComponent<ZoomInfo> viewComponent;

    /// Normal foreground colour of the message field (restored after a warning).
    private final Color messageDefaultColor;

    /**
     * Information about fonts and glyphs.
     */

    private HieroglyphResources hieroglyphResources;

    /// The shapes of the signs embedded in the current document; first part of
    /// [#viewShapes].
    private final EmbeddedSignShapeRepository embeddedSignShapes = new EmbeddedSignShapeRepository();

    /// The pictures of the current document (`%picture`).
    private final PictureRepository pictures = new PictureRepository();

    /// The shapes used by this view: the embedded signs, then the global ones.
    private final CompositeHieroglyphShapeRepository viewShapes = new CompositeHieroglyphShapeRepository();

    /// Have the embedded signs (or the pictures) changed since the document
    /// was loaded or saved?
    private boolean embeddedSignsModified = false;

    /// Called when the embedded signs change (the owner view updates its
    /// "unsaved changes" state).
    private Runnable embeddedSignsObserver = () -> {
    };

    private final ObservableEventListener<EmbeddedSignListChangedEvent> embeddedSignsListener = e -> {
        embeddedSignsModified = true;
        embeddedSignsObserver.run();
    };

    /// The pictures are stored with the embedded signs: a change to them is an
    /// unsaved change too (a new description, a replaced SVG...).
    private final ObservableEventListener<EmbeddedPictureListChangedEvent> picturesListener = e -> {
        embeddedSignsModified = true;
        embeddedSignsObserver.run();
    };

    /**
     * The document we are working on.
     */
    private MDCDocument mdcDocument;

    /**
     * Possible list of search results.
     * 
     */
    private List<MDCPosition> lastSearchResults = null;

    /**
     * An object which will learn when the view is modified (typically for us
     * the JSeshView).
     */
    private ObservableEventListener<TextEvent> owner;

    private final ObservableEventListener<TextEvent> delegatingObserver = e -> {
        // Tells the parent observer that the document has changed.
        if (owner != null) {
            owner.eventOccurred(e);
        }
    };

    private MDCIconFactory iconFactory;

    /**
     * Create a view model.
     *
     * @param hieroglyphResources information about hieroglyphic fonts.
     * @param style   the style of the new document.
     */
    public JSeshViewCore(HieroglyphResources hieroglyphResources, JSeshStyle style, MDCIconFactory iconFactory) {
        // The view draws and proposes the signs of its document before the global ones.
        viewShapes.addRepository(embeddedSignShapes);
        viewShapes.addRepository(hieroglyphResources.hieroglyphShapeRepository());
        hieroglyphResources = new HieroglyphResources(viewShapes, hieroglyphResources.database(),
                new EmbeddedSignPossibilityRepository(hieroglyphResources.possibilityRepository(),
                        embeddedSignShapes));
        this.hieroglyphResources = hieroglyphResources;
        this.iconFactory = iconFactory;
        viewComponent = new JSeshViewComponent<ZoomInfo>(hieroglyphResources, style, iconFactory);
        messageDefaultColor = viewComponent.getMessageField().getForeground();
        viewComponent.getEditor().setPictureSource(pictures);
        setCurrentDocument(new MDCDocument());

        // Activate the objects
        // The code model
        CodeModel codeModel = new CodeModel();
        MDCLineManager mdcLineManager = new MDCLineManager();

        getEditor().getWorkflow().typing().addTypingListener(codeModel);
        codeModel.inputModeChanged(getEditor().getWorkflow().typing().getMode());
        getEditor().getWorkflow().addMDCModelListener(mdcLineManager);
        viewComponent.getMdcField().addActionListener(mdcLineManager);
        viewComponent.getMdcField().getDocument().addDocumentListener(mdcLineManager);

        // Zoom combobox
        DefaultComboBoxModel<ZoomInfo> comboBoxModel = new DefaultComboBoxModel<>();
        for (int zoom : ZOOMFACTORS) {
            comboBoxModel.addElement(new ZoomInfo(zoom));
        }
        viewComponent.getZoomComboBox().setModel(comboBoxModel);
        viewComponent.getZoomComboBox().setSelectedIndex(7);
        viewComponent.getZoomComboBox().addActionListener(e -> doZoom());

        // Line alignment combobox
        viewComponent.getLineAlignmentComboBox().addActionListener(e -> changeLineAlignment());
        updateLineAlignmentComboBox();

        JPopupMenu hieroglyphicMenu = buildHieroglyphicMenus();
        JButton hieroglyphsButton = viewComponent.getHieroglyphsButton();
        hieroglyphsButton.setAction(new OpenHieroglyphicMenuAction(
                hieroglyphsButton, hieroglyphicMenu));
    }

    /// Zooms in or out, by steps of the zoom menu of the status bar.
    ///
    /// @param steps a number of steps (negative to zoom out).
    public void zoomBy(int steps) {
        JComboBox<ZoomInfo> combo = viewComponent.getZoomComboBox();
        int index = Math.max(0, Math.min(combo.getItemCount() - 1, combo.getSelectedIndex() + steps));
        combo.setSelectedIndex(index);
    }

    /// Zooms to 100 %.
    public void zoomToActualSize() {
        JComboBox<ZoomInfo> combo = viewComponent.getZoomComboBox();
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).zoom == 100) {
                combo.setSelectedIndex(i);
            }
        }
    }

    private void doZoom() {
        ZoomInfo zoomInfo = (ZoomInfo) viewComponent.getZoomComboBox().getSelectedItem();
        if (zoomInfo != null) {
            getEditor().setScale(zoomInfo.zoom / 100.0);
        }
    }

    public JMDCEditor getEditor() {
        return viewComponent.getEditor();
    }

    /// True while the alignment combo box is updated by the program, so that
    /// its action listener doesn't change the text.
    private boolean updatingLineAlignment = false;

    /// Shows the alignment of the current line (or of the selected lines) in
    /// the alignment combo box (also used for the columns of vertical text).
    private void updateLineAlignmentComboBox() {
        JComboBox<LineAlignment> box = viewComponent.getLineAlignmentComboBox();
        JSeshStyle style = getEditor().getJSeshStyle();
        TextOrientation orientation = getEditor().getWorkflow()
                .zones().getTextOrientationAtCaret(style.options().textOrientation());
        TextDirection direction = getEditor().getWorkflow()
                .zones().getTextDirectionAtCaret(style.options().textDirection());
        updatingLineAlignment = true;
        try {
            viewComponent.setLineAlignmentLayout(!direction.isLeftToRight(), !orientation.isHorizontal());
            box.setSelectedItem(getEditor().getWorkflow().lines().getAlignmentAtCaret().orElse(null));
        } finally {
            updatingLineAlignment = false;
        }
    }

    /// Gives the alignment chosen in the combo box to the current line (or to
    /// the selected lines).
    private void changeLineAlignment() {
        if (updatingLineAlignment) {
            return;
        }
        LineAlignment alignment = (LineAlignment) viewComponent.getLineAlignmentComboBox().getSelectedItem();
        if (alignment != null) {
            getEditor().getWorkflow().lines().setAlignment(alignment);
        }
        getEditor().requestFocusInWindow();
    }

    public MDCDocument getMdcDocument() {
        return mdcDocument;
    }

    public final void setCurrentDocument(MDCDocument newDocument) {
        if (mdcDocument != null) {
            mdcDocument.getHieroglyphicTextModel().removeListener(delegatingObserver);
            mdcDocument.getEmbeddedSigns().removeListener(embeddedSignsListener);
            mdcDocument.getPictures().removeListener(picturesListener);
        }
        mdcDocument = newDocument;
        mdcDocument.getHieroglyphicTextModel().addListener(delegatingObserver);
        mdcDocument.getEmbeddedSigns().addListener(embeddedSignsListener);
        mdcDocument.getPictures().addListener(picturesListener);
        embeddedSignsModified = false;
        embeddedSignShapes.bind(mdcDocument.getEmbeddedSigns());
        pictures.bind(mdcDocument.getPictures());
        DocumentPreferences prefs = mdcDocument.getDocumentPreferences();
        JSeshStyle newStyle = JSeshStyleHelper.applyDocumentPreferences(prefs, getEditor().getJSeshStyle());
        getEditor().setJSeshStyle(newStyle);
        getEditor().setHieroglyphiTextModel(mdcDocument.getHieroglyphicTextModel());
        updateLineAlignmentComboBox();
    }

    public void setEnabled(boolean enabled) {
        getEditor().setEnabled(enabled);
    }

    public JSeshViewComponent<ZoomInfo> getViewComponent() {
        return viewComponent;
    }

    /**
     * Gets original line number coordinates of a certain point in the text.
     * <p>
     * If the document contains line-number indications, like (vo, 3) which
     * reference the actual source document (ostracon, papyrus...), this
     * function will return the coordinates for a given point in text.
     *
     * @param position technical position in the JSesh document.
     * @return the position in the original document, or the empty string if
     *         none is found.
     */
    public String getOriginalDocumentCoordinates(MDCPosition position) {
        return getEditor().getOriginalDocumentCoordinates(position);
    }

    public void insertLineNumber(String line) {
        getEditor().getWorkflow().lines().insertLineNumber(line);
    }

    /**
     * Returns the current caret.
     * <p>
     * TODO : we should simplify this... the inner
     * code should not use so many layers.
     *
     * @return a caret.
     */
    public MDCCaret getCaret() {
        return getEditor().getWorkflow().getCaret();
    }

    /**
     * Returns the inner text representation.
     *
     * @return
     */
    public HieroglyphicText getHieroglyphicText() {
        return getEditor().getHieroglyphicTextModel().getHieroglyphicText();
    }

    /**
     * Synchronize the hieroglyphic editor and the optional mdc line display
     * below it.
     *
     * Plus clears the last search when the text has been modified.
     *
     * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
     */
    private final class MDCLineManager extends MDCModelEditionAdapter implements
            ActionListener, DocumentListener {

        private boolean textLineRefreshAsked = false;

        /// True while the MdC field is being filled by the program (not typed by the user).
        private boolean programmaticMdcUpdate = false;

        public void caretChanged(MDCCaret caret) {
            updateCurrentMDCLine();
            updateLineAlignmentComboBox();
        }

        public void textChanged() {
            updateCurrentMDCLine();
            updateLineAlignmentComboBox();
            lastSearchResults = null;
        }

        public void textEdited(ModelOperation op) {
            updateCurrentMDCLine();
            updateLineAlignmentComboBox();
            lastSearchResults = null;
        }

        /**
         * Mdc field update, performed "later", but still on the EDT.
         */
        public void updateMdCField() {
            textLineRefreshAsked = true;
            programmaticMdcUpdate = true;
            try {
                String s = getEditor().getWorkflow().lines().getCurrentLineAsMdc();
                viewComponent.getMdcField().setText(s);
            } finally {
                programmaticMdcUpdate = false;
            }
            textLineRefreshAsked = false;
        }

        /// Warn the user, once per edit, that typing MdC is not the preferred way to enter text.
        private void userEditedMdcField() {
            if (!programmaticMdcUpdate) {
                setWarningMessage(BundleHelper.getInstance().getLabel("mdcField.typingWarning"));
            }
        }

        @Override
        public void insertUpdate(DocumentEvent e) {
            userEditedMdcField();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            userEditedMdcField();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            // attribute changes only
        }

        /**
         * Called when the MdC text editor field has been validated. Don't
         * de-activate the MdC field update : it will show what has been
         * understood.
         */
        @Override
        public void actionPerformed(ActionEvent e) {
            getEditor().getWorkflow().lines().setCurrentLineFromMdc(viewComponent.getMdcField().getText());
        }

        /**
         * Update the displayed Manuel de codage line.
         */
        private void updateCurrentMDCLine() {
            // We don't need instant synchronization, especially if we are
            // moving
            // in the text at high speed.
            // Hence : when the text change, a mdc display change is only
            // *scheduled*.
            if (!this.textLineRefreshAsked) {
                textLineRefreshAsked = true;
                final Timer timer = new Timer(500, new ActionListener() {
                    public void actionPerformed(ActionEvent e) {
                        SwingUtilities.invokeLater(new Runnable() {
                            public void run() {
                                updateMdCField();
                            }
                        });
                    }
                });
                timer.setRepeats(false);
                timer.start();
            }
        }
    }

    /**
     * Monitors the display of the current code buffer.
     *
     * @author S. Rosmorduc
     */
    private class CodeModel implements TypingListener {

        @Override
        public void separatorChanged(char separator) {
            viewComponent.getSeparatorField().setText(String.valueOf(separator));
        }

        @Override
        public void codeChanged(String code) {
            viewComponent.getCodeField().setText(code);
        }

        @Override
        public void inputModeChanged(InputMode mode) {
            // The names of the mode actions are used as mode names.
            String actionID = switch (mode) {
                case HIEROGLYPHS -> ActionsID.SET_MODE_HIEROGLYPHS;
                case LATIN -> ActionsID.SET_MODE_LATIN;
                case ITALIC -> ActionsID.SET_MODE_ITALIC;
                case BOLD -> ActionsID.SET_MODE_BOLD;
                case TRANSLITERATION -> ActionsID.SET_MODE_TRANSLIT;
                case UPPERCASE_TRANSLITERATION -> ActionsID.SET_MODE_UPPERCASE_TRANSLIT;
                case LINE_NUMBER -> ActionsID.SET_MODE_LINENUMBER;
            };
            viewComponent.getInputModeLabel().setText(BundleHelper.getInstance().getLabel(actionID + ".Name"));
        }
    }

    /**
     * Data for the zoom combobox
     *
     * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
     */
    private static class ZoomInfo {

        int zoom;

        public ZoomInfo(int zoom) {
            this.zoom = zoom;
        }

        @Override
        public String toString() {
            return zoom + " %";
        }
    }

    /**
     * Build the hieroglyphic menu.
     *
     * @return a menu containing only "standard" glyphs.
     */
    private JPopupMenu buildHieroglyphicMenus() {
        HieroglyphicMenuMediator mediator = new HieroglyphicMenuMediator();
        List<HieroglyphFamily> families = HieroglyphFamilyHelper.localizedFamilies(hieroglyphResources.database());
        HieroglyphIconBuilder pictureBuilder = new HieroglyphIconBuilder(hieroglyphResources.hieroglyphShapeRepository(), viewComponent);

        // The icon size is given at 100 %: follow the interface scale.
        double iconScale = UIScale.getUserScaleFactor();

        JPopupMenu hieroglyphs = new JPopupMenu();

        hieroglyphs.setLayout(new GridLayout(14, 2));
        for (int i = 0; i < families.size(); i++) {
            HieroglyphFamily family = (HieroglyphFamily) families.get(i);

            HieroglyphicMenu fmenu = new HieroglyphicMenu(family.getCode()
                    + ". " + family.getDescription(), family.getCode(), 6, pictureBuilder, iconScale);

            fmenu.setHieroglyphicMenuListener(mediator);
            if (i < 25) {
                fmenu.setMnemonic(family.getCode().toUpperCase(Locale.ENGLISH).charAt(0));
            } else if (i == 25) {
                fmenu.setMnemonic(KeyEvent.VK_J);
            } else if (i == 26) {
                fmenu.setMnemonic(KeyEvent.VK_AMPERSAND);
            }
            hieroglyphs.add(fmenu);
        }

        HieroglyphicMenu[] others = new HieroglyphicMenu[] {
                new HieroglyphicMenu(JSeshMessages.getString("palette.family.tallNarrow"),
                        HieroglyphicMenu.TALL_NARROW, 6, pictureBuilder, iconScale),
                new HieroglyphicMenu(JSeshMessages.getString("palette.family.lowBroad"),
                        HieroglyphicMenu.LOW_BROAD, 6, pictureBuilder, iconScale),
                new HieroglyphicMenu(JSeshMessages.getString("palette.family.lowNarrow"),
                        HieroglyphicMenu.LOW_NARROW, 6, pictureBuilder, iconScale) };
        for (HieroglyphicMenu m : others) {
            hieroglyphs.add(m);
            m.setHieroglyphicMenuListener(mediator);
        }

        // hieroglyphs.setMnemonic(KeyEvent.VK_H);
        return hieroglyphs;
    }

    public void setMessage(String messsage) {
        viewComponent.getMessageField().setForeground(messageDefaultColor);
        viewComponent.getMessageField().setText(messsage);
    }

    /// Display a warning (in red) in the message field.
    public void setWarningMessage(String message) {
        viewComponent.getMessageField().setForeground(Color.RED);
        viewComponent.getMessageField().setText(message);
    }

    /**
     * Manages interactions between the menu and the view.
     *
     * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
     *
     */
    private class HieroglyphicMenuMediator implements HieroglyphicMenuListener {

        /**
         * Insert the sign in the document.
         */
        public void codeSelected(String code) {
            getEditor().getWorkflow().typing().addSign(code);

        }

        /**
         * Display sign informations.
         */
        public void enter(String code) {
            setMessage(code);
        }

        // Erase the message
        public void exit(String code) {
            setMessage("");
        }
    }

    /**
     * Sets the parent observer which will receive information when the view is
     * modified
     *
     * @param observer
     */
    public void setOwner(ObservableEventListener<TextEvent> observer) {
        this.owner = observer;
    }

    /// The signs embedded in the current document.
    public EmbeddedSignList getEmbeddedSigns() {
        return mdcDocument.getEmbeddedSigns();
    }

    /// The pictures stored in the current document (`pic1`...).
    public EmbeddedPictureList getPictures() {
        return mdcDocument.getPictures();
    }

    /// Removes all embedded signs and pictures, starting again from `sign1`
    /// and `pic1` (for a cleared view).
    public void clearEmbeddedSigns() {
        mdcDocument.getEmbeddedSigns().removeListener(embeddedSignsListener);
        mdcDocument.setEmbeddedSigns(new EmbeddedSignList());
        mdcDocument.getEmbeddedSigns().addListener(embeddedSignsListener);
        embeddedSignShapes.bind(mdcDocument.getEmbeddedSigns());
        mdcDocument.getPictures().removeListener(picturesListener);
        mdcDocument.setPictures(new EmbeddedPictureList());
        mdcDocument.getPictures().addListener(picturesListener);
        pictures.bind(mdcDocument.getPictures());
        embeddedSignsModified = false;
    }

    /// Have the embedded signs changed since the document was loaded or saved?
    public boolean isEmbeddedSignsModified() {
        return embeddedSignsModified;
    }

    /// Records that the embedded signs have been saved.
    public void markEmbeddedSignsSaved() {
        embeddedSignsModified = false;
    }

    /// Sets the code called when the embedded signs change.
    public void setEmbeddedSignsObserver(Runnable observer) {
        this.embeddedSignsObserver = observer == null ? () -> {
        } : observer;
    }

    /// The fonts and sign data of this view, embedded signs included.
    public HieroglyphResources getHieroglyphResources() {
        return hieroglyphResources;
    }

    /// Releases the links between this view and the shared resources.
    public void dispose() {
        viewShapes.detach();
    }

    public void doSearch(MdCSearchQuery query) {
        this.lastSearchResults = getEditor().doSearch(query);
        this.nextSearch();
    }

    public void nextSearch() {
        if (this.lastSearchResults != null) {
            if (!this.lastSearchResults.isEmpty()) {
                MDCPosition nextPos = this.lastSearchResults.get(0);
                this.lastSearchResults.remove(0); // not efficient. But who cares.
                getEditor().getWorkflow().moves().setCursor(nextPos);
            } else {
                this.lastSearchResults = null;
            }
        }
    }

    /**
     * The JSesh style of the current editor.
     * 
     * @return
     */
    public JSeshStyle getJSeshStyle() {
        LOGGER.log(Level.TRACE, () -> "Getting JSeshStyle from view component: " + viewComponent);
        return viewComponent.getJSeshStyle();
    }

    /**
     * The render Context of the current editor.
     */

    public JSeshRenderContext getRenderContext() {
        return viewComponent.getRenderContext();
    }

    public void setJSeshStyle(JSeshStyle jSeshStyle) {
        LOGGER.log(Level.TRACE, () -> "setJSeshStyle(" + jSeshStyle + ")");
        viewComponent.setJSeshStyle(jSeshStyle);
        mdcDocument.setDocumentPreferences(JSeshStyleHelper.jseshStyleToDocumentPreferences(jSeshStyle));
        updateLineAlignmentComboBox();
    }

    public void setFontInfo(FontInfo fontInfo) {
        LOGGER.log(Level.TRACE, () -> "setFontInfo(" + fontInfo + ")");
        JSeshStyle newStyle = fontInfo.applyApplyToJSeshStyle(getJSeshStyle());
        setJSeshStyle(newStyle);
    }

    public void setTextOrientation(TextOrientation textOrientation) {
        LOGGER.log(Level.TRACE, () -> "setTextOrientation(" + textOrientation + ")");
        setJSeshStyle(
                getJSeshStyle().copy().options(o -> o.textOrientation(textOrientation)).build());

    }

    public void setTextDirection(TextDirection textDirection) {
        setJSeshStyle(
                getJSeshStyle().copy().options(o -> o.textDirection(textDirection)).build());
    }

    /**
     * Creates the data needed for the graphical export of the current selection.
     *
     * <p>
     * If nothing is selected, the whole document will be exported.
     * 
     * @return a new ExportData object, containing the data needed for exporting the
     *         selection.
     */
    public ExportData createExportData(double scale) {
        return new ExportData(getRenderContext(), getCaret(),
                getHieroglyphicText(), scale);
    }

    /**
     * Insert a new gardiner code at the
     * 
     * @param code
     */
    public void insertCode(String code) {
        LOGGER.log(Level.TRACE, () -> "insertCode(" + code + ")");
        getEditor().getWorkflow().typing().addSign(code);
    }

    /**
     * Returns true if a selection is available.
     *
     * @return
     */
    public boolean hasSelection() {
        return getEditor().hasSelection();
    }


    /// Selects the page of the whole text around the cursor, even when the
    /// cursor is inside a zone or a cartouche.
    public void selectCurrentTextPage() {
        getEditor().getWorkflow().moves().selectCurrentTextPage();
    }

    /**
     * Select the current page. 
     */
    public void selectCurrentPage() {
        getEditor().getWorkflow().moves().selectCurrentPage();
    }

    /**
     * Select the current line.
     */
     public void selectCurrentLine() {
        getEditor().getWorkflow().moves().selectCurrentLine();
    }
}
