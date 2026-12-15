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
/*
* Created on 30 sept. 2004 by rosmord* 
* NOTE I have noticed a bad behaviour for the focus with 
* linux, using fvwm as window manager (and focus followmouse), and jdk1.5.0
* The problem doesn't appear with jdk1.4, nor with gnome and its default WM, 
* even in focus followmouse mode. So I don't know if this is java 1.5 or 
* fvwm's fault, I suppose it will eventually be solved.  
* See jsesh.misc.tests.TestFocus for a simple example. 
**/
package jsesh.ui.editor;

import org.qenherkhopeshef.swingUtils.PortableToolKit;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.Objects;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import javax.swing.Icon;
import java.awt.event.KeyEvent;
import java.awt.event.InputEvent;
import java.awt.event.ActionEvent;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;
import javax.swing.UIManager;
import javax.swing.Action;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.embeddedsigns.EmbeddedSignImport;
import jsesh.document.pictures.EmbeddedPictureImport;
import jsesh.document.pictures.EmbeddedPictureListChangedEvent;
import jsesh.document.pictures.PictureRepository;
import jsesh.document.pictures.PictureSource;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.document.embeddedsigns.EmbeddedSignShapeRepository;
import jsesh.ui.clipboard.JSeshFragment;
import jsesh.ui.clipboard.JSeshPasteFlavors;
import jsesh.ui.clipboard.MDCModelTransferable;
import jsesh.render.style.GeometrySpecification;
import jsesh.render.style.JSeshStyle;
import jsesh.render.style.PageSpecification;
import jsesh.render.draw.FreeItemLocator;
import jsesh.render.draw.FreeItemLocator.FreeItem;
import jsesh.render.draw.PageDecorationDrawer;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.glyphs.fonts.HieroglyphShapeRepositoryChangedEvent;
import jsesh.parser.MDCSyntaxError;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.ui.editor.arrows.ArrowKeyPolicy;
import jsesh.ui.editor.arrows.ArrowKeyPreferences;
import jsesh.model.ListOfTopItems;
import jsesh.model.MDCPosition;
import jsesh.model.TextScope;
import jsesh.model.HieroglyphicText;
import jsesh.glyphs.possibilities.Possibility;
import jsesh.io.mdc.MdcTextHelper;
import jsesh.render.layout.insert.InsertionRanker;
import jsesh.sharedvocabulary.InsertionDirection;
import jsesh.model.operations.ModelOperation;
import jsesh.model.unicode.MdCToUnicodeConverter;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.CursorShape;
import jsesh.render.draw.TextGeometry;
import jsesh.render.draw.MDCIconFactory;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;
import jsesh.ui.widgets.shadingMenuBuilder.ShadingMenuBuilder;
import jsesh.utils.swing.GraphicsUtils;
import jsesh.defaults.HieroglyphResources;
import jsesh.defaults.HieroglyphResourcesBuilder;
import jsesh.document.HieroglyphicTextModel;
import jsesh.document.MdCSearchQuery;
import jsesh.document.caret.MDCCaret;

/**
 * An editor for Manuel de codage text. If you want to manipulate the text, you
 * may do it through the workflow object.
 *
 * The names for the available actions are defined as constants in  
 * {@link MDCEditorKeyManager}
 *
 * @author rosmord
 */
public class JMDCEditor extends JPanel implements Scrollable {

    // LOGGER
    private static final Logger LOGGER = System.getLogger(JMDCEditor.class.getName());
    /**
     * Bottom margin of the editor.
     */
    private static final int BOTTOM_MARGIN = 5;

    /// Scrolling step, in pixels, when the editor is in a scroll pane.
    private static final int SCROLL_UNIT = 20;

    /// Should the lines be wrapped to the component's width? This is a
    /// view-level option: it is not part of the style, and thus not saved with
    /// the document, nor used for exports and copies.
    private boolean wrapToComponentWidth = false;

    /// The wrapping width used for the current view (0 if the lines are not
    /// wrapped).
    private double currentWrapWidth = 0;

    /// Display options for the editor only (printing and exports never show them).
    private boolean showKerningMarks = false;
    private boolean showLineBreakMarks = false;
    private boolean showZoneLimits = false;

    /// Are the dynamic tabs (`%tab`) shown? See [#setShowTabs(boolean)].
    private boolean showTabs = false;
    private boolean showPageLimits = true;

    /**
     * The current view we maintain.
     */
    private MDCView documentView;

    /**
     * Display scale for this window.
     */
    private double scale; // Should be a property !

    /**
     * Basic Information about drawing : fonts to use, line width, etc...
     *
     */
    JMDCEditorWorkflow workflow;

    /**
     * The object responsible for building transferable for the clipboard.
     */
    MDCModelTransferableBroker mdcModelTransferableBroker = new SimpleMDCModelTransferableBroker();

    /**
     * States that the caret has changed since last redraw.
     * <p>
     * The purpose of this variable is to ensure that scrolls to the caret
     * position are only done <em>after</em> view updates.
     */
    private boolean caretChanged = true;

    /**
     * Is this editor editable or read-only ?
     */
    private boolean editable = true;

    /**
     * Shareable style reference for this editor.
     */
    private JSeshStyleReference styleReference;

    /**
     * The source for hieroglyphic signs used by this editor.
     */
    private HieroglyphShapeRepository hieroglyphShapeRepository;

    /// The outline of an item of a free zone being moved with the mouse, in
    /// the root system of the view (see [FreeItemLocator]), or null.
    private Shape freeMoveOutline;

    /// The pictures of the document (`%picture`), [PictureSource#NONE] by
    /// default.
    private PictureSource pictureSource = PictureSource.NONE;

    // /**
    // * The code to draw the glyphs from the hieroglyphShapeRepository.
    // *
    // * Note: should probably be either merged or moved to local variables.
    // */
    // private HieroglyphDrawer hieroglyphsDrawer;

    /**
     * Do we want to draw page limits?
     */
    private boolean drawLimits = false;

    /**
     * Debugging of view placement.
     * Will draw a red rectangle around each quadrat.
     */
    private boolean debug = false;

    // ------------- Event listeners -----------------

    /**
     * Updates the view - will receive events asking for view updates.
     */
    private MDCViewUpdater viewUpdater;

    /**
     * Edition events (mouse and keyboard events)
     * This is in fact a controller.
     * 
     * N.B. We could separate mouse and focus events.
     */
    private final MDCEditorMouseAndFocusController mouseAndFocusController;

    /**
     * Listener for model changes.
     * Classical MVC implementation.
     */
    private final JMDCModelEditionListener mdcModelEditionListener;

    /// How this editor interprets the arrow keys. Not part of the document, and
    /// never changed automatically.
    private ArrowKeyPolicy arrowKeyPolicy = ArrowKeyPreferences.createPolicy();

    /**
     * Listener for changes in the style reference.
     */
    private PropertyChangeListener styleChangeListener = evt -> invalidateView();

    private ObservableEventListener<HieroglyphShapeRepositoryChangedEvent> shapeRepositoryListener = evt -> invalidateView();

    private final ObservableEventListener<EmbeddedPictureListChangedEvent> pictureListener = evt -> invalidateView();

    /**
     * Icon factory for building menus.
     * 
     * <p> Currently specific to each instance, which is a small waste of memory.
     */
    private MDCIconFactory mdcIconFactory;

    

    public JMDCEditor() {
        this(new HieroglyphicTextModel(), JSeshStyle.DEFAULT,
                HieroglyphResourcesBuilder.buildEmbedded());
    }

    public JMDCEditor(HieroglyphicTextModel data, JSeshStyle style, HieroglyphResources fontKit) {
        this(data, new JSeshStyleReference(style),fontKit);
    }

    /**
     * Full constructor for the editor, which lets the user choose every possible
     * parameter.
     * 
     * @param data                  the original text to edit.
     * @param styleReference        a reference to the style (which allows sharing
     *                              styles among editors and synchronizing them ).
     * @param hieroglyphsDrawer     source for hieroglyphs
     * @param possibilityRepository the system which will propose signs codes when a
     *                              transliteration is typed. It uses both the
     *                              hieroglyph
     *                              database and the glossary.
     */
    public JMDCEditor(HieroglyphicTextModel data, JSeshStyleReference styleReference,
           HieroglyphResources hieroglyphToolkit) {
        this(data, styleReference, hieroglyphToolkit,
                new MDCIconFactory(hieroglyphToolkit.hieroglyphShapeRepository()));
    }

    /// Full constructor, with an icon factory provided by the caller.
    ///
    /// The icons of the editor actions (cartouche, shade, philology...) are
    /// built with `iconFactory`. An application which scales its interface
    /// can thus share one factory, set to the right icon height, with all its
    /// components.
    ///
    /// @param data the original text to edit.
    /// @param styleReference a reference to the style.
    /// @param hieroglyphToolkit source for hieroglyphs and sign possibilities.
    /// @param iconFactory the factory (and cache) for the icons of the actions.
    public JMDCEditor(HieroglyphicTextModel data, JSeshStyleReference styleReference,
           HieroglyphResources hieroglyphToolkit, MDCIconFactory iconFactory) {
        LOGGER.log(Level.DEBUG, () -> "Creating new JMDCEditor");
        workflow = new JMDCEditorWorkflow(data, hieroglyphToolkit.possibilityRepository());
        this.hieroglyphShapeRepository = hieroglyphToolkit.hieroglyphShapeRepository();
        this.setStyleReference(styleReference);
        this.setBackground(Color.WHITE);
        this.setScale(2.0);

        mdcIconFactory = iconFactory;
        mdcModelEditionListener = new JMDCModelEditionListener();
        workflow.addMDCModelListener(mdcModelEditionListener);
        setFocusable(true);        
        viewUpdater = new MDCViewUpdater(this);
        mouseAndFocusController = new MDCEditorMouseAndFocusController();
        mouseAndFocusController.attachTo(this);
        documentView = recomputeDocumentView();
        new MDCEditorKeyManager(mdcIconFactory).addActionsTo(this);
        // The context menu from the keyboard: Shift-F10 and the context menu key.
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_F10, InputEvent.SHIFT_DOWN_MASK),
                CONTEXT_MENU_ACTION);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_CONTEXT_MENU, 0), CONTEXT_MENU_ACTION);
        getActionMap().put(CONTEXT_MENU_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showContextMenu(null);
            }
        });
    }

    /// The key of the action which opens the context menu, in the action map
    /// of the editor.
    private static final String CONTEXT_MENU_ACTION = "editor.showContextMenu";

    /// Builds the context menu, or null (no context menu: a right-click then
    /// extends the selection, as Shift-click does).
    private ContextMenuProvider contextMenuProvider;

    /// Sets what builds the context menu of this editor.
    ///
    /// @param provider the provider, or null for no context menu (a
    ///                 right-click then extends the selection, as in older
    ///                 versions).
    public void setContextMenuProvider(ContextMenuProvider provider) {
        this.contextMenuProvider = provider;
    }

    /// The provider of the context menu, or null.
    public ContextMenuProvider getContextMenuProvider() {
        return contextMenuProvider;
    }

    /// What a double-click on a picture does, or null for nothing.
    private Consumer<JMDCEditor> pictureActivationHandler;

    /// Sets what a double-click on a picture (`%picture`) does: typically,
    /// editing it. The picture is selected before the handler is called, so
    /// that the picture commands of the workflow act on it.
    ///
    /// @param handler the handler, or null for nothing.
    public void setPictureActivationHandler(Consumer<JMDCEditor> handler) {
        this.pictureActivationHandler = handler;
    }

    /// A double-click: if there is a handler and a picture under the mouse,
    /// selects the picture and calls the handler.
    ///
    /// @param p where the user clicked.
    void activatePictureAt(Point p) {
        if (pictureActivationHandler == null) {
            return;
        }
        Optional<MDCPosition> picture = pictureAtMouse(p);
        if (picture.isPresent()) {
            selectItem(picture.get());
            requestFocusInWindow();
            pictureActivationHandler.accept(this);
        }
    }

    /// The picture drawn under a point of the component.
    private Optional<MDCPosition> pictureAtMouse(Point p) {
        return new TextGeometry(getView(), getJSeshStyle()).pictureAt(toViewPoint(p));
    }

    /// Selects one item.
    ///
    /// @param item the path of the item (the position just before it).
    private void selectItem(MDCPosition item) {
        int[] after = item.getPath();
        after[after.length - 1]++;
        workflow.setCursor(item);
        workflow.setMark(MDCPosition.of(after));
    }

    /// Is an item (or the item it is part of) one of the selected items?
    ///
    /// @param item the path of the item.
    private boolean isSelectedItem(MDCPosition item) {
        MDCCaret caret = workflow.getCaret();
        if (!caret.hasSelection() || !caret.getScope().contains(item)) {
            return false;
        }
        int index = caret.getScope().localIndexOf(item);
        return caret.getLocalMinPosition().getIndex() <= index
                && index < caret.getLocalMaxPosition().getIndex();
    }

    /// Opens the context menu, if there is a provider.
    ///
    /// @param p where the user clicked, or null to open it at the cursor (from
    ///          the keyboard). A click outside the selection first moves the
    ///          cursor there, and clears the selection; a click inside it
    ///          keeps it, so that the commands act on it. A click on a picture
    ///          which isn't selected selects it.
    void showContextMenu(Point p) {
        if (contextMenuProvider == null) {
            return;
        }
        if (p != null) {
            // On a picture, the cursor alone wouldn't tell which one is meant.
            Optional<MDCPosition> picture = pictureAtMouse(p);
            if (picture.isPresent()) {
                if (!isSelectedItem(picture.get())) {
                    selectItem(picture.get());
                }
            } else if (!isInSelection(p)) {
                moveCursorToMouse(p);
                workflow.clearMark();
            }
        }
        requestFocusInWindow();
        JPopupMenu menu = contextMenuProvider.createContextMenu(this);
        if (menu == null || menu.getComponentCount() == 0) {
            return;
        }
        if (p == null) {
            Rectangle r = getCursorRectangle();
            menu.show(this, (int) r.getCenterX(), (int) r.getMaxY());
        } else {
            menu.show(this, p.x, p.y);
        }
    }

    /// The text position under a point of the component, or null.
    private MDCPosition positionAtMouse(Point p) {
        Point clickPoint = new Point((int) (p.x / getScale()), (int) (p.y / getScale()));
        return new TextGeometry(getView(), getJSeshStyle()).positionAt(clickPoint);
    }

    /// Is a point of the component inside the selection?
    private boolean isInSelection(Point p) {
        MDCCaret caret = workflow.getCaret();
        if (!caret.hasSelection()) {
            return false;
        }
        MDCPosition pos = positionAtMouse(p);
        if (pos == null) {
            return false;
        }
        // Compare in the scope of the selection: inside a zone or a cartouche,
        // the top-level positions of both ends are the same.
        TextScope scope = caret.getScope();
        if (!scope.contains(pos)) {
            return false;
        }
        int index = scope.localIndexOf(pos);
        int min = caret.getLocalMinPosition().getIndex();
        int max = caret.getLocalMaxPosition().getIndex();
        // A gap may be one of the ends; an item (index of the gap before it)
        // must be one of those selected.
        return scope.isGap(pos) ? min <= index && index <= max : min <= index && index < max;
    }

    /**
     * Changes the hieroglyphic text model containing the text to edit.
     * 
     * @param hieroglyphicTextModel
     */
    public void setHieroglyphiTextModel(
            HieroglyphicTextModel hieroglyphicTextModel) {
        workflow.setHieroglyphicTextModel(hieroglyphicTextModel);
        invalidateView();
    }

    public void addCodeChangeListener(MDCModelEditionListener l) {
        workflow.addMDCModelListener(l);
    }

    public void deleteCodeChangeListener(MDCModelEditionListener l) {
        workflow.deleteCodeChangeListener(l);
    }

    /**
     * Returns the style reference, which can be shared with other components.
     * 
     * @return the styleReference
     */
    public JSeshStyleReference getStyleReference() {
        return styleReference;
    }

    /**
     * Sets the style reference for this editor. This reference can be shared with
     * other components, which will then share the same style.
     * 
     * @param styleReference the styleReference to set
     */

    public void setStyleReference(JSeshStyleReference styleReference) {
        Objects.requireNonNull(styleReference);
        // If the operation doesn't change anything, do nothing.
        if (this.styleReference == styleReference) {
            return;
        }
        // Now, remove the previous configuration and install the new one.
        if (this.styleReference != null) {
            this.styleReference.removePropertyChangeListener(styleChangeListener);
        }
        this.styleReference = styleReference;
        // Don't register a listener if the component can't be displayed.
        if (isDisplayable()) {
            this.styleReference.addPropertyChangeListener(styleChangeListener);
        }
        invalidateView();
    }

    /**
     * Returns the current style for this editor.
     * 
     * @return
     */
    public JSeshStyle getJSeshStyle() {
        return styleReference.getStyle();
    }

    /**
     * Sets the style for this editor.
     * If the style reference is shared, it will change the style for all editors
     * using the same reference.
     * 
     * @param style the style to set.
     */
    public void setJSeshStyle(JSeshStyle style) {
        styleReference.setStyle(style);
    }

    /**
     * Returns the code buffer associated with this editor.
     *
     * @return the code buffer associated with this editor.
     */
    public String getCodeBuffer() {
        return workflow.getCurrentCode().toString();
    }

    /**
     * @return the model.
     *
     */
    public HieroglyphicTextModel getHieroglyphicTextModel() {
        return workflow.getHieroglyphicTextModel();
    }

    /**
     * returns the cursor associated with this object, or null if none. The
     * simple displayer has no cursor. Only its editor subclass has.
     *
     * @return the caret.
     */
    protected MDCCaret getMDCCaret() {
        return workflow.getCaret();
    }

    @Override
    public Dimension getPreferredSize() {
        if (getHieroglyphicTextModel() == null) {
            return new Dimension(600, 600);
        } else {
            MDCView v = getView();
            if (v.getWidth() == 0 || v.getHeight() == 0) {
                v.setWidth(14);
                v.setHeight(14);
            }
            return new Dimension((int) (scale * v.getWidth()), BOTTOM_MARGIN
                    + (int) (scale * v.getHeight()));
        }
    }

    /**
     * @return the scale
     *
     */
    public double getScale() {
        return scale;
    }

    /**
     * Returns a MDCView of the current hieroglyphicTextModel.
     * Build it if necessary.
     *
     * @return the view for the model.
     */
    public MDCView getView() {
        return documentView;
    }

    private MDCView recomputeDocumentView() {
        JSeshRenderContext renderContext = getDisplayRenderContext();
        currentWrapWidth = renderContext.jseshStyle().geometry().wrapWidth();
        documentView = new ViewBuilder().buildView(
                getHieroglyphicTextModel().getHieroglyphicText(),
                renderContext,
                buildTechRenderContext());
        revalidate();
        return documentView;
    }

    protected JSeshTechRenderContext buildTechRenderContext() {
        return JSeshTechRenderContext.buildForComponent(this);
    }

    /**
     * Return the workflow, which allows manipulation of the underlaying
     * hieroglyphicTextModel.
     *
     * @return Returns the workflow.
     */
    public JMDCEditorWorkflow getWorkflow() {
        return workflow;
    }

    /// A point of the component (in pixels), in the root system of the view
    /// of the text (see [FreeItemLocator]).
    Point2D toViewPoint(Point p) {
        return new Point2D.Double(p.x / getScale(), p.y / getScale());
    }

    /// The item of a free zone (zone or picture) drawn on top at a point of
    /// the component.
    ///
    /// @param p a point of the component, in pixels.
    /// @return the item, or empty if there is none.
    Optional<FreeItem> freeItemAt(Point p) {
        return new FreeItemLocator(getView()).itemAt(toViewPoint(p));
    }

    /// Shows (or hides, with null) the outline of an item of a free zone being
    /// moved with the mouse.
    ///
    /// @param outline the outline, in the root system of the view, or null.
    void setFreeMoveOutline(Shape outline) {
        this.freeMoveOutline = outline;
        repaint();
    }

    /**
     * Moves cursor to screen position p.
     *
     * @param p a point in screen position.
     */
    protected void moveCursorToMouse(Point p) {

        Point clickPoint = (Point) p.clone();
        // the display scale is none of TextGeometry's business (currently, that
        // is.)
        clickPoint.x = (int) (clickPoint.x / getScale());
        clickPoint.y = (int) (clickPoint.y / getScale());
        MDCPosition pos = new TextGeometry(getView(), getJSeshStyle()).positionAt(clickPoint);
        if (pos != null) {
            workflow.setCursor(pos);
        }
    }

    /**
     * Moves mouse to screen position p.
     *
     * @param p
     */
    protected void moveMarkToMouse(Point p) {
        Point clickPoint = (Point) p.clone();
        // the display scale is none of TextGeometry's business (currently, that
        // is.)
        clickPoint.x = (int) (clickPoint.x / getScale());
        clickPoint.y = (int) (clickPoint.y / getScale());
        MDCPosition pos = new TextGeometry(getView(), getJSeshStyle()).positionAt(clickPoint);
        workflow.setMark(pos);
    }

    /**
     * Preliminary operation for drawing this component.
     *
     * @param g
     */
    protected void drawBaseComponent(Graphics g) {
        super.paintComponent(g);
        Insets insets = getInsets();
        g.clipRect(insets.left, insets.top, getWidth() - insets.left
                - insets.right, getHeight() - insets.top - insets.bottom);
    }

    @Override
    protected void paintComponent(Graphics g) {
        drawBaseComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        GraphicsUtils.antialias(g2d);
        g2d.scale(scale, scale);

        // Either there are no page format specification (in which case there is
        // only
        // one infinitie page).
        // Used for debugging purposes.
        GeometrySpecification pageLayout = getJSeshStyle().geometry();
        if (showPageLimits && pageLayout.hasPage()) {
            // The page, and the area where the text is written.
            PageSpecification page = pageLayout.page();
            // Pages are stacked when the page has a height.
            int pages = page.isPaginated() ? page.pageCount(getView().getHeight()) : 1;
            g2d.setStroke(new BasicStroke((float) (1 / scale)));
            for (int i = 0; i < pages; i++) {
                double dy = i * (double) page.pageStride();
                g2d.setColor(Color.LIGHT_GRAY);
                g2d.draw(new Rectangle2D.Double(0, dy, page.pageWidth(), page.pageHeight()));
                g2d.setColor(Color.RED);
                g2d.draw(new Rectangle2D.Double(page.marginLeft(), dy + page.marginTop(),
                        page.usableWidth(),
                        page.pageHeight() > 0 ? page.usableHeight() : 0));
            }
            g2d.setStroke(new BasicStroke(1f));
        }
        if (pageLayout.hasPage() && pageLayout.page().isPaginated()) {
            // Page numbers and titles belong to the pages, not to the limits.
            PageSpecification page = pageLayout.page();
            g2d.setColor(Color.BLACK);
            for (int i = 0; i < page.pageCount(getView().getHeight()); i++) {
                PageDecorationDrawer.draw(g2d, getJSeshStyle(), i + 1, i * (double) page.pageStride());
            }
        }

        buildViewDrawer().drawViewAndSelection(g2d, getRenderContext(), buildTechRenderContext(), getView(), getMDCCaret());
        JSeshStyle cursorStyle = getRenderContext().jseshStyle();
        new TextGeometry(getView(), cursorStyle).cursorAt(getMDCCaret())
                .ifPresent(cursor -> cursor.paint(g2d, cursorStyle));
        if (freeMoveOutline != null) {
            // An item of a free zone being moved with the mouse.
            float dash = (float) (4 / scale);
            g2d.setColor(cursorStyle.painting().cursorColor());
            g2d.setStroke(new BasicStroke((float) (1.5 / scale), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] { dash, dash }, 0f));
            g2d.draw(freeMoveOutline);
        }

        if (caretChanged) {
            // Disarm caret change updates.
            caretChanged = false;
            // Show the cursor.
            Rectangle r = getCursorRectangle();
            if (!g.getClipBounds().contains(r)) {
                r.height += 4;
                r.width += 4;
                r.x -= 2;
                r.y -= 2;
                SwingUtilities.invokeLater(new VisibilityScroller(r));
            }
        }

    }

    /// Searches the text of this editor. The embedded signs of the editor's
    /// document, if any, are found under their Gardiner equivalent too.
    public java.util.List<MDCPosition> doSearch(MdCSearchQuery query) {
        EmbeddedSignList embeddedSigns = EmbeddedSignShapeRepository
                .find(getRenderContext().hieroglyphShapeRepository())
                .orElseGet(EmbeddedSignList::new);
        return getHieroglyphicTextModel().doSearch(query, embeddedSigns);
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
        return getHieroglyphicTextModel().getOriginalDocumentCoordinates(position);
    }

    /**
     * insert a line number at current insert position.
     *
     * @param line
     */
    public void insertLineNumber(String line) {
        workflow.insertLineNumber(line);
    }

    /*
     * Auxiliary class, used to redraw the window when the cursor is out of the
     * visible frame.
     */
    private class VisibilityScroller implements Runnable {

        Rectangle r;

        public VisibilityScroller(Rectangle r) {
            this.r = r;
        }

        /*
         * (non-Javadoc)
         * 
         * @see java.lang.Runnable#run()
         */
        public void run() {
            scrollRectToVisible(r);
            repaint();
        }
    }

    /*
     * Prints the content of this editor.
     * <p> Mostly obsolete by now. It's way better to export to specific graphical
     * formats.
     * 
     * @see javax.swing.JComponent#print(java.awt.Graphics)
     */
    public void print(Graphics g) {
        // Probably: build a drawer here.
        ViewDrawer printDrawer = new ViewDrawer();
        printDrawer.setClip(false);
        printDrawer.draw((Graphics2D) g, getRenderContext(), buildTechRenderContext(), getView());
    }

    /**
     * @param b
     *
     */
    public void setDebug(boolean b) {
        debug = b;
    }

    /**
     * Changes the scale of the drawing.
     * Doesn't touch the style, but pretends we have zoomed in or out.
     * 
     * @param d
     */
    public void setScale(double d) {
        if (d > 0.0) {
            scale = d;
            if (wrapToComponentWidth) {
                // The width available to the text, in layout units, changes.
                invalidateView();
            }
            repaint();
            revalidate();
        }
    }

    /// Moves the cursor to a given position (clamped to the text bounds).
    ///
    /// @param position the new insertion position.
    public void setInsertPosition(MDCPosition position) {
        getWorkflow().setCursor(position);
    }

    /// @return the current insertion position.
    public MDCPosition getInsertPosition() {
        return workflow.getCaret().getInsertPosition();
    }

    /**
     * Returns a rectangle describing the current cursor position.
     *
     * The rectangle coordinates are given in screen coordinates, not model
     * coordinates.
     *
     * @return a rectangle describing the current cursor position.
     */
    protected Rectangle getCursorRectangle() {
        MDCCaret caret = workflow.getCaret();
        Rectangle2D r1 = null;
        if (caret.getInsert().isInner()) {
            // Inside a quadrat or a cartouche: follow the cursor itself.
            r1 = new TextGeometry(getView(), getJSeshStyle()).cursorAt(caret.getInsertExactPosition())
                    .map(CursorShape::bounds).orElse(null);
        }
        if (r1 == null) {
            r1 = new TextGeometry(getView(), getJSeshStyle()).areaAround(caret.getInsert().getTopLevelPosition());
        }
        int w = (int) (r1.getWidth() * getScale());
        int h = (int) (r1.getHeight() * getScale());
        if (w < 2) {
            w = 2;
        }
        if (h < 2) {
            h = 2;
        }
        Rectangle r = new Rectangle((int) (r1.getX() * getScale()),
                (int) (r1.getY() * getScale()), w, h);
        return r;
    }

    /**
     * Chooses between lines and columns for main text. Should change
     * orientation in sub zones when a zone system is created.
     *
     * @param orientation
     */
    public void setTextOrientation(TextOrientation orientation) {
        setJSeshStyle(getJSeshStyle().copy().options(opts -> opts.textOrientation(orientation)).build());
    }

    /**
     * Choose between right-to-left and left-to-right text direction.
     *
     * @param direction the new TextDirection
     */
    public void setTextDirection(TextDirection direction) {
        setJSeshStyle(getJSeshStyle().copy().options(o -> o.textDirection(direction)).build());
    }

    /**
     * Returns the current text orientation.
     * <p>
     * Note: currently, an editor has a single text orientation. We could consider
     * having
     * a contextual text orientation depending on the position of the cursor.
     * 
     * @return
     */
    public TextOrientation getTextOrientation() {
        return getJSeshStyle().options().textOrientation();
    }

    /**
     * Returns the current text direction.
     * 
     * <p>
     * Note: currently, an editor has a single text direction. We could consider
     * having
     * a contextual text direction depending on the position of the cursor.
     *
     * @return current TextDirection
     */
    public TextDirection getTextDirection() {
        return getJSeshStyle().options().textDirection();
    }

    /// The text orientation where the caret stands (a zone may override the
    /// document's).
    public TextOrientation getTextOrientationAtCaret() {
        return getWorkflow().getTextOrientationAtCaret(getTextOrientation());
    }

    /// The text direction where the caret stands (a zone may override the
    /// document's).
    public TextDirection getTextDirectionAtCaret() {
        return getWorkflow().getTextDirectionAtCaret(getTextDirection());
    }

    /// Name of the property fired when [#setArrowKeyPolicy(ArrowKeyPolicy)]
    /// changes the policy.
    public static final String ARROW_KEY_POLICY_PROPERTY = "arrowKeyPolicy";

    /// @return how this editor interprets the arrow keys.
    public ArrowKeyPolicy getArrowKeyPolicy() {
        return arrowKeyPolicy;
    }

    /// Sets how this editor interprets the arrow keys. Fires
    /// [#ARROW_KEY_POLICY_PROPERTY] if the policy changes.
    ///
    /// @param policy the new policy.
    public void setArrowKeyPolicy(ArrowKeyPolicy policy) {
        ArrowKeyPolicy old = this.arrowKeyPolicy;
        this.arrowKeyPolicy = java.util.Objects.requireNonNull(policy);
        firePropertyChange(ARROW_KEY_POLICY_PROPERTY, old, policy);
    }

    public void invalidateView() {
        documentView = recomputeDocumentView();
        revalidate();
        repaint();
    }

    public char getCurrentSeparator() {
        return getWorkflow().getCurrentSeparator();
    }

    private class JMDCModelEditionListener implements MDCModelEditionListener {

        private static final String CLASS_FULL_NAME = "jsesh.ui.editor.JMDCEditor";

        @Override
        public void textEdited(ModelOperation op) {
            op.accept(viewUpdater);
            LOGGER.log(Level.DEBUG, () -> "Text edited");
            caretChanged = true;
            // FIXME : only call revalidate if the dimensions have changed.
            revalidate();
            repaint();
        }

        @Override
        public void textChanged() {
            LOGGER.log(Level.DEBUG, ()->"Text changed");
            invalidateView();
        }

        @Override
        public void caretChanged(MDCCaret caret) {
            LOGGER.log(Level.DEBUG, ()->"Caret changed");
            caretChanged = true;
            repaint();
        }

        @Override
        public void codeChanged(StringBuffer code) {
            // NO-OP.
        }

        @Override
        public void separatorChanged() {
            // NO-OP
        }

        @Override
        public void focusGained(StringBuffer code) {
            // NO-OP.
        }

        @Override
        public void focusLost() {
            // NO-OP.
        }
    }

    /**
     * Paste the content of the clipboard into this editor, at the insert
     * position.
     *
     * <p>
     * Currently supports cut and paste from other JSesh editors, and plain text
     * from other editors. It might be interesting to propose some kind of
     * switch to paste plain text as Manuel de Codage code later.
     *
     * <p>
     * Text which uses signs embedded in its document ({@code sign1}...) comes
     * with these signs ({@link JSeshFragment}). They are added to the signs of
     * this editor's document (if its shape repository has them, see
     * {@link EmbeddedSignShapeRepository#find}), and the codes of the pasted
     * text are renumbered to match. A sign whose SVG is already in the
     * document is not added twice.
     *
     * <p>
     * Other project : we should also support html in a basic way.
     */
    public void paste() {
        Clipboard clipboard = PortableToolKit.createToolkit().getSystemClipboard();

        try {
            Transferable t = clipboard.getContents(this);
            if (t != null) {
                if (t.isDataFlavorSupported(JSeshPasteFlavors.JSeshFragmentFlavor)) {
                    pasteFragment((JSeshFragment) t.getTransferData(JSeshPasteFlavors.JSeshFragmentFlavor));
                } else if (t.isDataFlavorSupported(JSeshPasteFlavors.ListOfTopItemsFlavor)) {
                    ListOfTopItems l = (ListOfTopItems) t
                            .getTransferData(JSeshPasteFlavors.ListOfTopItemsFlavor);
                    workflow.insertElements(l);
                } else if (t.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                    String string = (String) t
                            .getTransferData(DataFlavor.stringFlavor);
                    workflow.insertPlainText(string);
                }
            }
        } catch (IllegalStateException exception) {
            exception.printStackTrace();
        } catch (UnsupportedFlavorException exception) {
            exception.printStackTrace();
        } catch (IOException exception) {
            exception.printStackTrace();
        }

    }

    /// Pastes text with its embedded signs and pictures. They are added only
    /// if the text could be inserted. Without embedded signs (or pictures) in
    /// this editor, the codes are pasted as they are.
    private void pasteFragment(JSeshFragment fragment) {
        Optional<EmbeddedSignImport> plan = EmbeddedSignShapeRepository
                .find(getRenderContext().hieroglyphShapeRepository())
                .map(fragment::adaptTo);
        Optional<EmbeddedPictureImport> picturePlan = pictureSource.getPictureList()
                .map(fragment::adaptPicturesTo);
        if (workflow.insertElements(fragment.items())) {
            plan.ifPresent(EmbeddedSignImport::commit);
            picturePlan.ifPresent(EmbeddedPictureImport::commit);
        }
    }

    /**
     * Copy the selected area in this editor into the clipboard.
     */
    public void copy() {
        HieroglyphicText top = getWorkflow().getSelectionAsHieroglyphicText();
        MDCModelTransferable transferable = mdcModelTransferableBroker
                .buildTransferable(top, getRenderContext());
        PortableToolKit.createToolkit().getSystemClipboard()
                .setContents(transferable, null);
    }

    public void copy(DataFlavor[] dataFlavors) {
        HieroglyphicText top = getWorkflow().getSelectionAsHieroglyphicText();
        MDCModelTransferable transferable = mdcModelTransferableBroker
                .buildTransferable(top, getRenderContext(), dataFlavors);
        PortableToolKit.createToolkit().getSystemClipboard()
                .setContents(transferable, null);

    }

    /**
     * Copy the selection as plain Unicode text on the clipboard.
     */
    public void copyAsUnicode() {
        copyAsUnicodeImpl(false);
    }

    /**
     * Copy the selection as plain Unicode text on the clipboard.
     */
    public void copyAsUnicodeWithFormatControls() {
        copyAsUnicodeImpl(true);
    }

    private void copyAsUnicodeImpl(boolean useFormatChars) {
        HieroglyphicText top = getWorkflow().getSelectionAsHieroglyphicText();
        MdCToUnicodeConverter converter = new MdCToUnicodeConverter();
        converter.setIncludeFormatControlChars(useFormatChars);
        converter.setIncludeApproximations(mdcModelTransferableBroker.isUnicodeApproximationsWanted());
        converter.setTextDirection(getTextDirection());
        String toCopy = converter.convertToPlainUnicode(top);
        PortableToolKit.createToolkit().getSystemClipboard()
                .setContents(new StringSelection(toCopy), null);
    }

    /**
     * Cut the selected area.
     */
    public void cut() {
        copy();
        getWorkflow().removeSelectedText();
    }

    /**
     * Sets a broker will be used to manage copy/paste operations.
     *
     * <p>
     * A default broker is provided. It uses default values, and is not suitable for
     * customization.
     * 
     * <p>
     * The JSesh application uses its own broker, which is initialized with the
     * application preferences.
     * 
     * TODO : provide a factory method which will allow one to share preferences in
     * a consistent way when one wants it.
     * 
     * @param mdcModelTransferableBroker The mdcModelTransferableBroker to set.
     */
    public void setMdcModelTransferableBroker(
            MDCModelTransferableBroker mdcModelTransferableBroker) {
        this.mdcModelTransferableBroker = mdcModelTransferableBroker;
    }

    public void clearText() {
        getWorkflow().clear();
    }

    /**
     * Sets the content of this element, giving it a text in manuel de codage
     * format.
     *
     * @param mdcText
     * @throws RuntimeException encapsulating a MDCSyntaxError
     */
    public void setMDCText(String mdcText) {
        try {
            getWorkflow().setMDCCode(mdcText);
            invalidateView();
        } catch (MDCSyntaxError e) {
            throw new RuntimeException(e);
        }
    }

    public String getMDCText() {
        return getWorkflow().getMDCCode();
    }

    /**
     * @return the editable
     */
    public boolean isEditable() {
        return editable;
    }

    /**
     * @param editable the editable to set
     */
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    public void showShadingPopup() {
        ShadingMenuBuilder menuBuilder = new ShadingMenuBuilder() {
            protected Action buildAction(int shadingCode, String mdcLabel) {
                return new EditorShadeAction(JMDCEditor.this, shadingCode,
                        mdcLabel, mdcIconFactory);
            }
        };
        JPopupMenu shadingPopup = menuBuilder.buildPopup();

        // Create specific actions for this popup ?????
        // (the labels for these one is too long).
        // P.S. Only shade zone seems necessary. Unshade is not as useful.
        shadingPopup.add(getActionMap().get(ActionsID.SHADE_ZONE));
        shadingPopup.add(getActionMap().get(ActionsID.UNSHADE_ZONE));

        Rectangle r = getCursorRectangle();

        shadingPopup.show(this, (int) r.getCenterX(), (int) r.getCenterY());

    }

    /// Opens a list of the possible signs for the code just typed.
    ///
    /// This is an alternative to cycling through the possibilities with the space
    /// key. If a code has been typed but not yet accepted, it is accepted first,
    /// as the space key would do. Beeps if there is nothing to choose from.
    public void showPossibilitiesPopup() {
        if (!isEditable() || !isShowing()) {
            return;
        }
        if (workflow.prepareChoiceOfPossibility()) {
            new ChoicePopup<>(this, new ChoicePopup.Choices<Possibility>() {
                @Override
                public List<Possibility> items() {
                    return workflow.getPossibilityChoices();
                }

                @Override
                public int selectedIndex() {
                    return workflow.getSelectedPossibilityIndex();
                }

                @Override
                public void select(int index) {
                    workflow.selectPossibility(index);
                }

                @Override
                public String label(Possibility possibility) {
                    return possibility.asMdC();
                }

                @Override
                public Icon icon(Possibility possibility) {
                    try {
                        return mdcIconFactory.buildImage(possibility.asMdC());
                    } catch (RuntimeException e) {
                        // A glossary entry which can't be drawn is still listed by its code.
                        return null;
                    }
                }
            }).show(getCursorRectangle());
        } else {
            getToolkit().beep();
        }
    }

    /// Groups two items into an insertion (`%insert`), or changes an existing insertion.
    ///
    /// - If the item before the cursor is an insertion (and nothing is selected),
    ///   opens a list of the other ways of inserting, best first;
    /// - otherwise, groups the two selected items, or the two items before the
    ///   cursor, choosing the best way automatically. Using the command again then
    ///   opens the list.
    ///
    /// Beeps if there is nothing to group.
    ///
    /// @see JMDCEditorWorkflow#groupAsInsertion(InsertionRanker)
    public void groupAsInsertion() {
        if (!isEditable()) {
            return;
        }
        InsertionRanker ranker = new InsertionRanker(getRenderContext(), buildTechRenderContext());
        if (workflow.hasInsertionBeforeCaret()) {
            if (isShowing() && workflow.prepareChoiceOfInsertion(ranker)) {
                showInsertionPopup();
            } else {
                getToolkit().beep();
            }
        } else if (!workflow.groupAsInsertion(ranker)) {
            getToolkit().beep();
        }
    }

    /// Groups two items into a stack (`%stack`): one drawn over the other.
    ///
    /// Beeps if there is nothing to group.
    ///
    /// @see JMDCEditorWorkflow#groupAsStack()
    public void groupAsStack() {
        if (!isEditable()) {
            return;
        }
        if (!workflow.groupAsStack()) {
            getToolkit().beep();
        }
    }

    /// Opens the list of the ways of inserting, with the compass beside it.
    ///
    /// The choices must have been prepared in the workflow.
    @SuppressWarnings("unchecked")
    private void showInsertionPopup() {
        InsertionChoices choices = new InsertionChoices();
        Color background = UIManager.getColor("PopupMenu.background");
        ChoicePopup<InsertionChoice>[] popup = new ChoicePopup[1];
        InsertionCompass compass = new InsertionCompass(
                background != null ? background : getBackground(), new InsertionCompass.Listener() {
                    @Override
                    public void directionChosen(InsertionDirection direction) {
                        workflow.selectInsertionDirection(direction);
                        popup[0].refresh();
                        choices.updateCompass();
                    }

                    @Override
                    public void enlargementChanged(int deltaDw, int deltaDh) {
                        workflow.changeInsertionEnlargement(deltaDw, deltaDh);
                        popup[0].refresh();
                        choices.updateCompass();
                    }
                });
        choices.compass = compass;
        choices.updateCompass();
        popup[0] = new ChoicePopup<>(this, choices, compass);
        // The keypad layout: 7 8 9 / 4 5 6 / 1 2 3.
        for (int digit = 1; digit <= 9; digit++) {
            InsertionDirection direction = compass.directionAt(2 - (digit - 1) / 3, (digit - 1) % 3);
            Runnable choose = () -> {
                workflow.selectInsertionDirection(direction);
                popup[0].refresh();
                choices.updateCompass();
            };
            // On some keyboards (e.g. French), digits are typed with shift.
            popup[0].addKey("typed " + digit, "direction" + digit, choose);
            popup[0].addKey("shift typed " + digit, "shiftDirection" + digit, choose);
            popup[0].addKey("NUMPAD" + digit, "numpadDirection" + digit, choose);
        }
        int step = InsertionCompass.STEP;
        addEnlargementKey(popup[0], choices, "alt RIGHT", step, 0);
        addEnlargementKey(popup[0], choices, "alt LEFT", -step, 0);
        addEnlargementKey(popup[0], choices, "alt UP", 0, step);
        addEnlargementKey(popup[0], choices, "alt DOWN", 0, -step);
        popup[0].show(getCursorRectangle());
    }

    private void addEnlargementKey(ChoicePopup<InsertionChoice> popup, InsertionChoices choices, String key,
            int deltaDw, int deltaDh) {
        popup.addKey(key, "enlarge " + key, () -> {
            InsertionChoice current = workflow.getSelectedInsertion();
            // As the steppers: no change when the enlargement has no effect.
            if (current == null || (deltaDw != 0 && !current.insert().getDirection().usesDw())
                    || (deltaDh != 0 && !current.insert().getDirection().usesDh())) {
                return;
            }
            workflow.changeInsertionEnlargement(deltaDw, deltaDh);
            popup.refresh();
            choices.updateCompass();
        });
    }

    /// The ways of inserting a group, as shown in the popup list.
    private class InsertionChoices implements ChoicePopup.Choices<InsertionChoice> {
        /// The compass beside the list, kept in sync with the selection.
        private InsertionCompass compass;

        void updateCompass() {
            InsertionChoice current = workflow.getSelectedInsertion();
            if (compass != null && current != null) {
                compass.update(current.insert().getDirection(), workflow::getInsertionChoice,
                        workflow.getInsertionDw(), workflow.getInsertionDh());
            }
        }

        @Override
        public List<InsertionChoice> items() {
            return workflow.getInsertionChoices();
        }

        @Override
        public int selectedIndex() {
            return workflow.getSelectedInsertionIndex();
        }

        @Override
        public void select(int index) {
            workflow.selectInsertion(index);
            updateCompass();
        }

        @Override
        public void cancel(int originalIndex) {
            workflow.cancelChoiceOfInsertion();
        }

        @Override
        public String label(InsertionChoice choice) {
            return choice.insert().getDirection().getCode() + " " + Math.round(choice.scale() * 100) + "%";
        }

        @Override
        public Icon icon(InsertionChoice choice) {
            HieroglyphicText text = new HieroglyphicText();
            text.addTopItem(choice.insert().deepCopy().buildTopItem());
            try {
                return mdcIconFactory.buildImage(MdcTextHelper.toMdc(text));
            } catch (RuntimeException e) {
                return null;
            }
        }

        @Override
        public boolean isDimmed(InsertionChoice choice) {
            return !choice.fits();
        }
    }

    /**
     * Has the current document some unsaved changes ?
     *
     * @return
     */
    public boolean mustSave() {
        return workflow.mustSave();
    }

    public boolean hasSelection() {
        return workflow.getCaret().hasSelection();
    }

    /**
     * Insert one sign with a given code.
     *
     * @param code
     */
    public void insert(String code) {
        workflow.addSign(code);
    }

    /**
     * Should <em>all</em> small signs be vertically centered
     *
     * @param center
     */
    public void setSmallSignsCentered(boolean center) {
        setJSeshStyle(getJSeshStyle().copy().options(o -> o.smallSignCentered(center)).build());
    }

    /**
     * are <em>all</em> small signs be vertically centered
     *
     * @return true if it is the case.
     */
    public boolean isSmallSignsCentered() {
        return getJSeshStyle().options().smallSignCentered();
    }

    public HieroglyphicText getSelection() {
        return workflow.getSelectionAsHieroglyphicText();
    }

    /**
     * Returns the current render context.
     * <p>
     * This is the context for the document itself, as used for exports and
     * copies. It doesn't include the view-level options of the editor (see
     * {@link #getDisplayRenderContext()}).
     * 
     * @return
     */
    public JSeshRenderContext getRenderContext() {
        return new JSeshRenderContext(getJSeshStyle(), hieroglyphShapeRepository, pictureSource);
    }

    /// The pictures this editor draws (`%picture`).
    public PictureSource getPictureSource() {
        return pictureSource;
    }

    /// Sets where this editor finds the pictures of its text (`%picture`).
    /// When it is a [PictureRepository], the view is laid out again whenever
    /// its pictures change.
    ///
    /// @param newSource the pictures, or null for none.
    public void setPictureSource(PictureSource newSource) {
        if (pictureSource instanceof PictureRepository r && isDisplayable()) {
            r.removeListener(pictureListener);
        }
        pictureSource = newSource == null ? PictureSource.NONE : newSource;
        if (pictureSource instanceof PictureRepository r && isDisplayable()) {
            r.addListener(pictureListener);
        }
        invalidateView();
    }

    /// The render context used to build the editor's own view: the document's
    /// context, plus the wrapping to the component's width when it is active
    /// (the alignment of the lines is then ignored).
    ///
    /// @return the render context for the view displayed by this editor.
    JSeshRenderContext getDisplayRenderContext() {
        if (getJSeshStyle().geometry().hasPage()) {
            // A page fixes the width of the lines: it prevails over the component's.
            return getRenderContext();
        }
        double wrapWidth = componentWrapWidth();
        if (wrapWidth <= 0) {
            return getRenderContext();
        }
        // The display is optimised for reading, not WYSIWYG: the lines are not aligned.
        JSeshStyle style = getJSeshStyle().copy().geometry(g -> g.wrapWidth(wrapWidth))
                .options(o -> o.ignoreLineAlignment(true)).build();
        return new JSeshRenderContext(style, hieroglyphShapeRepository, pictureSource);
    }

    /// The wrapping width implied by the component's size, in layout units.
    ///
    /// @return the width, or 0 if the lines are not wrapped to the component's width
    /// (or if the component has no size yet).
    private double componentWrapWidth() {
        if (!wrapToComponentWidth) {
            return 0;
        }
        Insets insets = getInsets();
        double pixels = getWidth() - insets.left - insets.right;
        return pixels > 0 ? Math.floor(pixels / scale) : 0;
    }

    /// Should the lines be wrapped to the width of this component?
    ///
    /// This is a view option: it doesn't change the document or its style.
    /// Only horizontal text is concerned.
    ///
    /// This is the only kind of soft wrapping which depends on the state of the
    /// editor. If the document defines a page, the page prevails. See "Wrap to
    /// component width" in `00_Documents/documentation/technical_glossary.md`.
    ///
    /// @param wrapToComponentWidth true to wrap the lines.
    public void setWrapToComponentWidth(boolean wrapToComponentWidth) {
        if (this.wrapToComponentWidth != wrapToComponentWidth) {
            this.wrapToComponentWidth = wrapToComponentWidth;
            invalidateView();
        }
    }

    public boolean isWrapToComponentWidth() {
        return wrapToComponentWidth;
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        if (wrapToComponentWidth && documentView != null && componentWrapWidth() != currentWrapWidth) {
            invalidateView();
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return SCROLL_UNIT;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        int visible = orientation == javax.swing.SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
        return Math.max(SCROLL_UNIT, visible - SCROLL_UNIT);
    }

    /// The editor takes the width of its viewport when the lines are wrapped, and
    /// when the text is narrower than the viewport (so that the background of the
    /// editor, not the one of the scroll pane, fills the window).
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return wrapToComponentWidth
                || getParent() instanceof JViewport viewport && viewport.getWidth() > getPreferredSize().width;
    }

    /// The editor takes the height of its viewport when the text is smaller than
    /// the viewport.
    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport viewport && viewport.getHeight() > getPreferredSize().height;
    }

    /**
     * Lifecycle method to ensure internal observers don't create
     * memory leaks.
     * 
     */
    @Override
    public void addNotify() {
        LOGGER.log(Level.DEBUG, () -> "Calling addNotify on component " + this);
        super.addNotify();
        // Re-register listeners
        if (styleReference != null) {
            // Note that the version of addPropertyChangeListener used by
            // JSeshStyleReference doesn't create duplicates
            // so we don't need to check if the listener is already registered.
            styleReference.addPropertyChangeListener(styleChangeListener);
        }
        if (hieroglyphShapeRepository != null) {
            LOGGER.log(Level.DEBUG, () -> "registering listener " + this);
            hieroglyphShapeRepository.addListener(shapeRepositoryListener);
        }
        if (pictureSource instanceof PictureRepository r) {
            r.addListener(pictureListener);
        }
    }

    /**
     * * Lifecycle method (don't call it!) to ensure internal observers don't create
     * memory leaks.
     */
    @Override
    public void removeNotify() {
        LOGGER.log(Level.DEBUG, "Calling removeNotify on component " + this);
        // Unregister listeners
        if (styleReference != null) {
            styleReference.removePropertyChangeListener(styleChangeListener);
        }
        if (hieroglyphShapeRepository != null) {
            LOGGER.log(Level.DEBUG, () -> "unregistering listener " + this);
            hieroglyphShapeRepository.removeListener(shapeRepositoryListener);
        }
        if (pictureSource instanceof PictureRepository r) {
            r.removeListener(pictureListener);
        }
        super.removeNotify();
    }

   

    /// Builds a drawer for painting this editor on screen, with the display options set.
    protected ViewDrawer buildViewDrawer() {
        ViewDrawer drawer = new ViewDrawer();
        drawer.setClip(true);
        drawer.setShowKerningMarks(showKerningMarks);
        drawer.setShowLineBreakMarks(showLineBreakMarks);
        drawer.setShowZoneLimits(showZoneLimits);
        if (showZoneLimits) {
            drawer.setHighlightedZone(workflow.getCurrentZone().orElse(null));
        }
        drawer.setShowTabs(showTabs);
        return drawer;
    }

    /// Show kerning operators as marks, as paragraph marks in a word processor.
    /// Only this editor is concerned: printing and exports never show them.
    ///
    /// @param showKerningMarks true to show the marks.
    public void setShowKerningMarks(boolean showKerningMarks) {
        this.showKerningMarks = showKerningMarks;
        repaint();
    }

    public boolean isShowKerningMarks() {
        return showKerningMarks;
    }

    /// Show explicit line breaks as marks, as paragraph marks in a word processor.
    /// Lines which are only wrapped to the window width get no mark.
    /// Only this editor is concerned: printing and exports never show them.
    ///
    /// @param showLineBreakMarks true to show the marks.
    public void setShowLineBreakMarks(boolean showLineBreakMarks) {
        this.showLineBreakMarks = showLineBreakMarks;
        repaint();
    }

    public boolean isShowLineBreakMarks() {
        return showLineBreakMarks;
    }

    /// Shows or hides the limits of zones (`%zone(...)`), which are otherwise
    /// invisible. Only this editor is concerned: printing and exports never
    /// show them.
    ///
    /// @param showZoneLimits true to show the limits.
    public void setShowZoneLimits(boolean showZoneLimits) {
        this.showZoneLimits = showZoneLimits;
        repaint();
    }

    public boolean isShowZoneLimits() {
        return showZoneLimits;
    }

    /// Shows or hides the dynamic tabs (`%tab`), which are otherwise
    /// invisible: a blue mark at their tab stop, with the stop index. Only
    /// this editor is concerned: printing and exports never show them.
    ///
    /// @param showTabs true to show the tabs.
    public void setShowTabs(boolean showTabs) {
        this.showTabs = showTabs;
        repaint();
    }

    public boolean isShowTabs() {
        return showTabs;
    }

    /// Shows or hides the limits of the pages (the edge of each page, and the
    /// area inside the margins) when the document has a page. They are shown by
    /// default. Only this editor is concerned: printing and exports never show
    /// them.
    ///
    /// @param showPageLimits true to show the limits.
    public void setShowPageLimits(boolean showPageLimits) {
        this.showPageLimits = showPageLimits;
        repaint();
    }

    public boolean isShowPageLimits() {
        return showPageLimits;
    }

    /**
     * Draw quadrat limits for debugging purposes.
     * @param drawLimits true if we want to draw the quadrats limits, false otherwise.
     */
    public void setDrawLimits(boolean drawLimits) {
        this.drawLimits = drawLimits;
        repaint();
    }   
}
