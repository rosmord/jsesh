/*
 * Created on 28 nov. 2004
 *
 * This file is distributed under the GNU Lesser Public Licence.
 * 
 * (c) Serge Rosmorduc.
 */
package jsesh.ui.widgets.groupEditor;

import jsesh.render.draw.DisplayColorsHelper;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Dimension2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import javax.swing.JPanel;
import javax.swing.event.MouseInputListener;

import jsesh.render.style.JSeshStyle;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.constants.TextDirection;
import jsesh.model.AbsoluteGroup;
import jsesh.model.Hieroglyph;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.elements.HieroglyphDrawer;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;
import jsesh.utils.swing.GraphicsUtils;

/**
 * Editor for groups and ligatures.
 * <p>
 * when a sign is selected, a red frame is drawn around it. moving this frame
 * will move the sign. The handles in the frame corner, and around the frame,
 * allow resizing. shift and mouse movement allow rotation.
 * <p>
 * The cursor will change accordingly.
 * <p>
 * Ergonomics of the handles :
 * <ul>
 * <li>If we keep the aspect ratio of the glyph (which is currently the case),
 * the handle can't be placed at mouse position. Some extra visual feedback is
 * probably needed.
 * <li>The same goes for rotation.
 * </ul>
 *
 * @author rosmord
 */
@SuppressWarnings("serial")
public final class GroupEditor extends JPanel {

    /**
     * The group we are editing.
     */
    private AbsoluteGroup group;

    /**
     * The current rendering context. This is used to build the view, and to draw
     * it.
     */
    private JSeshRenderContext jSeshRenderContext;

    private GroupEditorListener groupEditorListener = new DoNothingEditorListener();

    private GroupEditorDrawingPreferences groupEditorDrawingPreferences;

    // the selected sign.
    private int selected = -1;

    private GroupEditorMode groupEditorMode = new DoNothingGroupEditorMode();

    public GroupEditor(JSeshRenderContext jSeshRenderContext) {
        groupEditorDrawingPreferences = new GroupEditorDrawingPreferences();
        setRenderContext(jSeshRenderContext);
        setBackground(DisplayColorsHelper.displayBackground());
        LowLevelControl control = new LowLevelControl();
        addMouseListener(control);
        addMouseMotionListener(control);
        // TODO : fix the system so that it handle right-to-left signs.
        // Currently, we simply force left-to-right order
        //
        // DrawingSpecification specs =
        // groupEditorDrawingPreferences.getDrawingSpecifications().copy();
        // specs.setTextDirection(TextDirection.LEFT_TO_RIGHT);
        // groupEditorDrawingPreferences.setDrawingSpecifications(specs);
    }

    public void setGroupEditorEventListener(GroupEditorListener groupEditorControl) {
        this.groupEditorListener = groupEditorControl;
    }

    public void setGroupEditorMode(GroupEditorMode groupEditorMode) {
        this.groupEditorMode = groupEditorMode;
        this.groupEditorListener = groupEditorMode.buildTool(this);
        repaint();
    }

    public GroupEditorMode getGroupEditorMode() {
        return groupEditorMode;
    }

    /**
     * Translates a mouse event into a significant group editor event.
     *
     * @param e
     * @return the corresponding event.
     */
    private GroupEditorEvent buildEvent(MouseEvent e) {
        GroupEditorEvent result = null;
        Point2D p = getModelPoint(e.getPoint());
        MDCView v = getView();

        // First, test handles for the selected shape.
        if (selected != -1) {
            MDCView subv = v.getSubView(selected);
            // Test the selected sign handles.
            GroupEditorHandle handles[] = groupEditorMode.getHandles(this, subv);
            for (int i = 0; result == null && i < handles.length; i++) {
                if (handles[i].getShape().contains(p)) {
                    result = new GroupEditorEvent(group, p, selected,
                            handles[i].getHpos(), handles[i].getVpos());
                }
            }
        }

        // Test all shapes.
        // First, we try an exact system, based on actual shapes.
        // However, the click must fall on a "black" line.
        for (int i = 0; (result == null) && i < v.getNumberOfSubviews(); i++) {
            // Test the view itself.
            MDCView subv = v.getSubView(i);
            Hieroglyph h = group.getHieroglyphAt(i);

            Area s1 = getGlyphArea(subv, h);
            if (s1.contains(p)) {
                result = new GroupEditorEvent(group, p, i);
            }
        }
        if (result == null) {
            result = new GroupEditorEvent(group, p, -1);
        }
        return result;
    }

    /**
     * Should probably move somewhere else.
     *
     * @param subv
     * @param h
     * @return
     */
    private Area getGlyphArea(MDCView subv, Hieroglyph h) {
        JSeshStyle specs = jSeshRenderContext.jseshStyle();
        HieroglyphDrawer drawer = new HieroglyphDrawer(jSeshRenderContext.hieroglyphShapeRepository());
        Area area;
        if (h.getType() == SymbolCodes.SMALLTEXT) {
            // Doesn't need to be very accurate.
            JSeshTechRenderContext techRenderContext = JSeshTechRenderContext.buildForComponent(this);
            Dimension2D dims = specs.smallTextDimensions(techRenderContext, h.getSmallText());
            double height = h.getRelativeSize() / 100.0 * dims.getHeight();
            double width = h.getRelativeSize() / 100.0 * dims.getWidth();
            area = new Area(new Rectangle2D.Double(subv.getPosition().x, subv.getPosition().y, width, height));
        } else {
            area = drawer.getSignArea(
                    h.getCode(), subv.getPosition().x, subv.getPosition().y,
                    h.getRelativeSize() / 100.0, h.getRelativeSize() / 100.0,
                    h.getAngle(), h.isReversed());
        }
        return area;
    }

    /**
     * @return Returns the group.
     */
    public AbsoluteGroup getGroup() {
        if (group != null) {
            return group;
        } else {
            return new AbsoluteGroup();
        }
    }

    public int getHandleSize() {
        return groupEditorDrawingPreferences.getHandleSize();
    }

    public int getLineWidth() {
        return groupEditorDrawingPreferences.getLineWidth();
    }

    /**
     * Return a point in model coordinates
     *
     * @param p : a point in screen coordinates.
     * @return a point in model coordinates
     */
    private Point2D getModelPoint(Point p) {
        double x = (p.getX() / groupEditorDrawingPreferences.getScale()
                - groupEditorDrawingPreferences.getSideMargin());
        double y = (p.getY() / groupEditorDrawingPreferences.getScale() - groupEditorDrawingPreferences.getTopMargin());
        return new Point2D.Double(x, y);
    }

    @Override
    public Dimension getPreferredSize() {
        if (group == null) {
            return new Dimension(640, 480);
        } else {
            MDCView v = getView(); // Probably the first call to getView().
            int w = (int) ((v.getWidth() + 2 * groupEditorDrawingPreferences.getSideMargin())
                    * groupEditorDrawingPreferences.getScale());
            int h = (int) ((v.getHeight() + 2 * groupEditorDrawingPreferences.getTopMargin())
                    * groupEditorDrawingPreferences.getScale());
            return new Dimension(w, h);
        }
    }

    public double getScale() {
        return groupEditorDrawingPreferences.getScale();
    }

    /**
     * Return the index of the selected element, or -1 if none.
     *
     * @return the index of the selected element, or -1 if none.
     */
    public int getSelected() {
        return selected;
    }

    public double getSideMargin() {
        return groupEditorDrawingPreferences.getSideMargin();
    }

    public double getTopMargin() {
        return groupEditorDrawingPreferences.getTopMargin();
    }

    private MDCView getView() {
        MDCView view;
        if (group != null) {
            ViewBuilder builder = new ViewBuilder();
            JSeshTechRenderContext jSeshTechRenderContext = JSeshTechRenderContext.buildForComponent(this);
            view = builder.buildView(group, jSeshRenderContext, jSeshTechRenderContext);
        } else {
            view = new MDCView(null);
        }
        return view;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        GraphicsUtils.doWithTemporaryGraphics(
                () -> g.create(),
                g2d -> {
                    // The view is rebuilt for each redraw, as it's very simple.
                    MDCView view = getView();
                    JSeshTechRenderContext techRenderContext = JSeshTechRenderContext.buildSimpleContext(g, 1.0);

                    g2d.scale(getScale(), getScale());
                    g2d.translate(getSideMargin(), getTopMargin());
                    double wd = (getLineWidth() / g2d.getTransform().getScaleX());

                    if (group != null) {
                        // draw the signs
                        ViewDrawer drawer = new ViewDrawer();
                        drawer.draw(g2d, DisplayColorsHelper.displayContext(jSeshRenderContext), techRenderContext,
                                view);
                        // Draw the frame around the selected sign.
                        if (selected >= 0) {
                            // The view for this sign :
                            MDCView v = view.getSubView(selected);
                            // For absolute groups, the view placement is ... absolute
                            // (This could be a bug source, if we changed the layout for
                            // this element)
                            Point2D orig = getViewPosition(v);
                            double w = v.getWidth();
                            double h = v.getHeight();

                            g2d.setColor(Color.RED);
                            g2d.setStroke(new BasicStroke((float) wd));
                            // Draw the frame
                            g2d
                                    .draw(new Rectangle2D.Double(orig.getX(), orig.getY(),
                                            w, h));
                            // Draw the handles
                            GroupEditorHandle handles[] = groupEditorMode.getHandles(this, v);
                            for (int i = 0; i < handles.length; i++) {
                                g2d.draw(handles[i].getShape());
                            }

                        }
                    }
                    g2d.setColor(Color.RED);
                    // Sets the actual width for drawing :
                    float f[] = { 0.5f, 1 };
                    g2d.setStroke(new BasicStroke((float) (wd / 2), BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_MITER, 2, f, 0));

                    g2d.draw(new Line2D.Double(0, 0, 1000, 0));
                    g2d.draw(new Line2D.Double(0, 0, 0, 1000));
                });

    }

    /**
     * @param group The group to set.
     */
    public void setGroup(AbsoluteGroup group) {
        this.group = group;
        selected = -1;
        repaint();
        revalidate();
    }

    public void setHandleSize(int handleSize) {
        groupEditorDrawingPreferences.setHandleSize(handleSize);
    }

    public void setLineWidth(int lineWidth) {
        groupEditorDrawingPreferences.setLineWidth(lineWidth);
    }

    public void setScale(double scale) {
        groupEditorDrawingPreferences.setScale(scale);
        revalidate();
    }

    public void setSelected(int selected) {
        this.selected = selected;
        repaint();
    }

    public void setSideMargin(double sideMargin) {
        groupEditorDrawingPreferences.setSideMargin(sideMargin);
        revalidate();
    }

    public void setTopMargin(double topMargin) {
        groupEditorDrawingPreferences.setTopMargin(topMargin);
        revalidate();
    }

    /**
     * moves the selected sign. TODO : move this method (or part of it) to
     * MoveTool ?
     *
     * @param dx
     * @param dy
     */
    public void move(double dx, double dy) {
        if (selected != -1) {
            HieroglyphDrawer drawer = new HieroglyphDrawer(jSeshRenderContext.hieroglyphShapeRepository());
            Hieroglyph h = group.getHieroglyphAt(selected);
            double unitLength = drawer.getGroupUnitLength();
            double x = h.getX() + dx / unitLength;
            double y = h.getY() + dy / unitLength;
            h.setExplicitPosition((int) x, (int) y, h.getRelativeSize());
            revalidate();
            repaint();
        }
    }

    /**
     * Set selected sign position and scale.
     * If scale is below 5, it will be set at 5 anyway.
     * 
     * @param positionAndScale the new values of position and scale for the selected
     *                         sign.
     */
    public void setPositionAndSize(PositionAndScale positionAndScale) {
        Hieroglyph h = getSelectedSign();
        if (h != null) {
            h.setExplicitPosition(positionAndScale.getX(), positionAndScale.getY(),
                    (positionAndScale.getScale() < 5) ? 5 : positionAndScale.getScale());
            repaint();
            invalidate();
        }
    }

    public void rotate(int angle) {
        if (selected != -1) {
            Hieroglyph h = group.getHieroglyphAt(selected);
            h.setAngle((int) angle);
            repaint();
            revalidate();
        }
    }

    /**
     * Not too reliable system for sub view positions.
     *
     * @param subview
     * @return the position of subview.
     */
    Point2D getViewPosition(MDCView subview) {
        return new Point2D.Double(subview.getPosition().x, subview
                .getPosition().y);
    }

    /**
     * Questionable method to access view information.
     *
     * @return
     */
    MDCView getSelectedView() {
        if (selected != -1) {
            return getView().getSubView(selected);
        } else {
            return null;
        }
    }

    Hieroglyph getSelectedSign() {
        if (selected != -1) {
            return group.getHieroglyphAt(selected);
        } else {
            return null;
        }
    }

    public GroupEditorDrawingPreferences getGroupEditorDrawingPreferences() {
        return groupEditorDrawingPreferences;
    }

    public void resetSign() {
        if (selected != -1) {
            Hieroglyph h = group.getHieroglyphAt(selected);
            h.setExplicitPosition(0, 0, 100);
            repaint();
            revalidate();
        }
    }

    /**
     * select the next glyph in group.
     */
    public void next() {
        if (group != null) {
            selected = (selected + 2) % (group.getNumberOfChildren() + 1) - 1;
            repaint();
        }
    }

    /**
     * Select previous glyph in group.
     */
    public void previous() {
        if (group != null) {
            selected = selected - 1;
            if (selected == -2) {
                selected = group.getNumberOfChildren() - 1;
            }
            repaint();
        }
    }

    public void setRenderContext(JSeshRenderContext jSeshRenderContext) {
        // Ensure drawing specs are left to right.
        // A better system for drawingSpecs (with immutable and
        // DrawingSpecificationProperty) would be nice.
        this.jSeshRenderContext = jSeshRenderContext.copy()
                .jseshStyle(s -> s.options(opt -> opt.textDirection(TextDirection.LEFT_TO_RIGHT))).build();
        repaint();
        revalidate();
    }

    /**
     * Scale a coordinate in the object's coordinate system to a coordinate in the MDC Group.
     * 
     * Coordinates in MdC are expressed as 1/1000 of A1 length.
     * @param coord a coordinate in the Graphics2D space
     * @returns the coordinate scaled to the JSesh MDC coordinate system.
     */
    public int screenUnitToGroupUnit(Double coord) {
        HieroglyphDrawer drawer = new HieroglyphDrawer(jSeshRenderContext.hieroglyphShapeRepository());
        double unitLength =  drawer.getGroupUnitLength();
        
        return (int) (coord / unitLength);
    }

    /**
     * At this level, the group editor control's function is just to build
     * events.
     *
     * @author rosmord
     */
    class LowLevelControl implements MouseInputListener {

        @Override
        public void mouseClicked(MouseEvent e) {
            groupEditorListener.mouseClicked(buildEvent(e));
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            groupEditorListener.mouseDragged(buildEvent(e));
        }

        @Override
        public void mouseEntered(MouseEvent e) {
            groupEditorListener.mouseEntered(buildEvent(e));
        }

        @Override
        public void mouseExited(MouseEvent e) {
            groupEditorListener.mouseExited(buildEvent(e));
        }

        @Override
        public void mouseMoved(MouseEvent e) {
            groupEditorListener.mouseMoved(buildEvent(e));
        }

        @Override
        public void mousePressed(MouseEvent e) {
            groupEditorListener.mousePressed(buildEvent(e));
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            groupEditorListener.mouseReleased(buildEvent(e));
        }
    }
}
