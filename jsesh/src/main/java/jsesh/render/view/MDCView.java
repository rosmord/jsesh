package jsesh.render.view;

import java.awt.Dimension;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.Hieroglyph;
import jsesh.model.ModelElement;
import jsesh.model.SubCadrat;

/**
 * Base class for all view elements. A view element is a view of an MDC model
 * element.
 * 
 * <p>
 * <b>About coordinates : </b> we take hereby the convention that the y axis is
 * oriented bottomward (as in so-called "text mode").
 * 
 * <p>
 * Note that the view class is <em>not</em> intended to be "intelligent". The
 * methods available are quite numerous, but very, very basic. The layout is
 * done by the layout classes. In particular, no reference is made nor should be
 * made in this class to DrawingSpecification.
 * 
 * <p>
 * A view's coordinates are expressed in the reference system of its container
 * view. A view, as a container, can be oriented left-to-right or right-to-left
 * (I don't see currently any interest for top-to-bottom vs. bottom-to-top). In
 * left-to-right-system, 0,0 is the top-left part of the container view, and the
 * coordinates designate the top-left corner of the subview. In right-to-left
 * system, 0,0 is the top-right corner, the coordinates designate the top-right
 * corner of the subview, and the x axis is oriented to the right, as far as
 * views go. Drawing will take place in the normal way (? is this a good idea
 * ?).
 * 
 * <p>
 * any view contains the following information :
 * 
 * <p>
 * Scaling and dimensions : scaling and dimensions are really two different
 * things in this class. An important thing to note is that
 * <em> a view's dimensions are quite independant of those of its subviews.</em>
 * One might think of a subview which will be partly outside the view.
 * 
 * The scale is in fact the <em>Inner scale</em> of the view, i.e. the scale
 * used to draw elements inside the view (and the subviews). So, scaling a view
 * won't always modify its width or height. If one wants a view to be just large
 * enough for its subviews, one should call fitToSubViews(),
 * <em>after all subviews have been placed and computed</em>. If some subview is
 * modified thereafter, fitToSubViews() should be called once more.
 * 
 * <p>
 * deltaBaseX and deltaBaseY are modifiers which describe the difference between
 * the "standard" base lines and column and those for this view. Normally, the
 * tops of the views are aligned in horizontal text. Note that those values are
 * used for computing the position of the view. Once this is done, the position
 * is completely defined.
 * 
 * <p>
 * This file is free Software under the LGPL. (c) Serge Rosmorduc
 * 
 * <h3>Use of views to represent pages:</h3>
 * Note that views can be used to represent pages. It's quite easy to have a
 * whole document view (the size of a page), and each page is itself a view.
 * Now, if we want to draw a particular page, the page "n" will be the "nth"
 * page of the view. The software must of course be aware of this.
 * <p>
 * for drawing a whole document as <em>one</em> drawing, the layout algorithm
 * will do the following :
 * <ul>
 * <li>if there is no page specification, simply build a view of the whole
 * document
 * <li>if there is a page specification, build a global view of the document,
 * but lay out the subviews one above the other (and not one following the
 * other).
 * </ul>
 * 
 * @author rosmord
 */

public class MDCView implements ViewBox {

	private static final AffineTransform IDENTITY = new AffineTransform();
	// ATTRIBUTES.

	/**
	 * Rotation angle of this model.
	 */
	private double angle;

	/// The rotation of this view in its parent, in degrees, clockwise (see
	/// [#setRotation(double)]). Unlike [#angle], it turns the view itself, not
	/// its content.
	private double rotation;

	/**
	 * This view's displacement relative to the reference point.
	 */

	private double deltaBaseX, deltaBaseY;

	/**
	 * True if this view can be stretched to accomodate a larger width.
	 */
	private boolean xStretchable;

	/**
	 * True if this view can be stretched to accomodate a larger height.
	 */
	private boolean yStretchable;

	/**
	 * Determines the view internal coordinate system.
	 */

	private TextDirection direction;

	/// The orientation of the text this view belongs to: it may differ from the
	/// document's inside a zone. `null` if not laid out yet.
	private TextOrientation orientation;

	/**
	 * The underlying model
	 */
	private ModelElement model;

	/**
	 * Parent view, if any;
	 */

	private MDCView parent;

	private MDCView next;

	private MDCView previous;

	Point2D.Double position;

	/**
	 * subviews, if any
	 */

	private List<MDCView> subViews;

	/**
	 * size of this view (seen from <em>outside</rm>).
	 */

	private double width, height;

	/// The positions of the rules between the lines (or the columns) of a text,
	/// in the layout system of this view: y for lines, x for columns. Only set
	/// on the content of a zone, which may draw them.
	private double[] separators = new double[0];

	/// For the view of a zone which fills its line (`%zone[fill=yes]`): its
	/// length along the lines of its parent before it was stretched (its
	/// *natural length*, frame included). NaN for other views.
	private double naturalLength = Double.NaN;

	// **************************************************************************************************
	// BASIC METHODS

	private double xScale;

	private double yScale;

	/**
	 * Constructor for ContainerView.
	 * 
	 * @param model
	 */
	public MDCView(ModelElement model) {
		setModel(model);
		xScale = 1.0;
		yScale = 1.0;
		angle = 0.0;
		height = 0.0;
		width = 0.0;
		subViews = null;
		// affineTransform = null;
		position = new Point2D.Double();
		direction = TextDirection.LEFT_TO_RIGHT;
		parent = null;
		previous = null;
		next = null;
		xStretchable = false;
		yStretchable = false;
	}

	/**
	 * Add a subview to a view.
	 * 
	 * @param subview
	 */

	public void add(MDCView subview) {
		addAt(getNumberOfSubviews(), subview);
	}

	/**
	 * Fix "previous" and "next" fields for a particular element. if index is
	 * out of bounds, no-op
	 * 
	 * @param index
	 */
	private void fixSlibingsAt(int index) {
		if (index < 0 || index >= getNumberOfSubviews())
			return;
		MDCView subv = getSubView(index);
		// previous element
		if (index > 0)
			subv.previous = getSubView(index - 1);
		else
			subv.previous = null;
		// next
		if (index < getNumberOfSubviews() - 1)
			subv.next = getSubView(index + 1);
		else
			subv.next = null;

	}

	/**
	 * @param i
	 * @param subView
	 */
	public void addAt(int i, MDCView subView) {
		getSubViews().add(i, subView);
		fixSlibingsAt(i - 1);
		fixSlibingsAt(i);
		fixSlibingsAt(i + 1);
		subView.parent = this;
	}

	/**
	 * center the subviews horizontally for this view.
	 */

	public void centerSubViewHorizontally() {
		for (int i = 0; i < getNumberOfSubviews(); i++) {
			MDCView sub = getSubView(i);
			double space = (getInternalWidth() - sub.getWidth()) / 2.0;
			sub.getPosition().x = space;
		}
	}

	/**
	 * Center the subviews vertically.
	 * 
	 */
	public void centerSubViewsVertically() {
		for (int i = 0; i < getNumberOfSubviews(); i++) {
			MDCView sub = getSubView(i);
			double space = (getInternalHeight() - sub.getHeight()) / 2.0;
			sub.getPosition().y = space;
		}
	}

	/**
	 * Suppresses all subviews for this view.
	 */
	public void clear() {
		for (int i = 0; i < getSubViews().size(); i++) {
			getSubView(i).parent = null;
			getSubView(i).next = null;
			getSubView(i).previous = null;
		}
		getSubViews().clear();
	}

	/**
	 * Utility function building the affine transform associated with the view
	 * from data such as scale, angle, x, y.
	 * 
	 * This view will be used to draw and place elements inside the view.
	 */

	private AffineTransform computeAffineTransform() {
		AffineTransform affineTransform;
		// We expect that in lots of cases, the affine transform will be
		// identity.
		// point. It will be the drawing system's job to position the correct
		// origin.
		// IMPORTANT : We suppressed all data relative to translation in this
		// method,
		// for the translation is handled before calling.
		if (xScale == 0 && yScale == 0 && angle == 0) {
			affineTransform = IDENTITY;
		} else {
			affineTransform = new AffineTransform();
			// rotation and scale
			// Rotation
			if (angle != 0) {
				affineTransform.rotate(angle);
			}
			// scale
			if (xScale != 1.0 || yScale != 1.0) {
				affineTransform.scale(xScale, yScale);
			}
		}
		return affineTransform;
	}

	/**
	 * Distribute subviews vertically, so that they fill the space. Their
	 * dimensions are not modified. If there is only one subview nothing is
	 * done.
	 */

	public void distributeFromTopToBottom() {
		if (getNumberOfSubviews() > 1) {
			ViewIterator i = iterator();
			// Compute the space needed for the subviews.
			double minH = getSumOfSubViewsHeights();
			// Space left will be distributed :
			double interSpace = (getInternalHeight() - minH)
					/ (getNumberOfSubviews() - 1);

			double y = 0;
			i = iterator();
			while (i.hasNext()) {
				MDCView v = i.next();
				v.getPosition().y = y;
				y += v.getHeight() + interSpace;
			}
		}
	}

	/**
	 * (Re)distribute this view's subview, so that they fill the available
	 * horizontal space. the subview's scales and shape doesn't change
	 */

	public void distributeHorizontally() {
		int n = getNumberOfSubviews();
		if (n > 1) {
			// Compute the available space.
			// Space left will be distributed :
			double minW = getSumOfSubViewsWidths();
			double interSpace = (getInternalWidth() - minW) / (n - 1);
			ViewIterator i = iterator();
			double x = 0;
			while (i.hasNext()) {
				MDCView v = i.next();
				v.resetPos();
				v.getPosition().x = x;
				x += v.getWidth() + interSpace;
			}
		}
	}

	/**
	 * Compute the dimensions of this view so that it contains exactly its
	 * subviews.
	 * <p>
	 * If doTranslate is true, the subviews will be moved; else they won't, and
	 * the view might actually be larger than needed.
	 * 
	 * @param doTranslate
	 *            if true, subviews will be translated.
	 */
	public void fitToSubViews(boolean doTranslate) {
		width = 0.0;
		height = 0.0;
		Rectangle2D area = null;

		if (getNumberOfSubviews() == 0) {
			width = 0;
			height = 0;
            return; // Fix... the following code assume there are children.
		}

		/*
		 * The following algorithm is independant of the actual view
		 * orientation.
		 */

		// Compute the actual view area
		ViewIterator it = iterator();
		while (it.hasNext()) {
			MDCView subView = it.next();
			Rectangle2D subViewArea = new Rectangle2D.Double(
					subView.getPosition().x, subView.getPosition().y,
					subView.getOuterWidth(), subView.getOuterHeight());
			if (area == null)
				area = subViewArea;
			else
				area.add(subViewArea);
		}

		if (doTranslate) {
			// Now, bring the origin to 0,0.
			it = iterator();
			while (it.hasNext()) {
				MDCView subView = it.next();
				subView.getPosition().x -= area.getMinX();
				subView.getPosition().y -= area.getMinY();
			}
			width = area.getWidth() * xScale;
			height = area.getHeight() * yScale;
		} else {
			width = (area.getMaxX()) * xScale;
			height = (area.getMaxY()) * yScale;
		}
	}

	/**
	 * returns the affine transformation used to draw the view's elements.
	 * 
	 * @return AffineTransform
	 */
	public AffineTransform getAffineTransform() {
		AffineTransform affineTransform = computeAffineTransform();
		/*
		 * if (affineTransform == null) computeAffineTransform();
		 */
		return affineTransform;
	}

	/**
	 * Returns the angle.
	 * 
	 * @return double
	 */
	public double getAngle() {
		return angle;
	}

	// Subview manipulation

	/**
	 * gets the horizontal relative position.
	 * <p>
	 * When computing the layout, we use the notion of current point (somehow as
	 * in HTML layout), which is where the current algorithm would want to place
	 * this view. However, some views have they own idea about their placement. For instance,
	 * latin text will not have the same vertical alignment as quadrats.  So {@link #deltaBaseX} and {@link #deltaBaseY}
	 * are somehow similar to the notion of relative position in HTML.
	 * 
	 * <p> Note that this is actually only used for latin text (as of 2013/2/25).
	 * 
	 * @return Returns the deltaBaseX.
	 */
	public double getDeltaBaseX() {
		return deltaBaseX;
	}

	/**
	 * gets the vertical relative position.
	 * 
	 * @return Returns the deltaBaseY.
	 * @see #getDeltaBaseX()
	 */
	public double getDeltaBaseY() {
		return deltaBaseY;
	}

	/**
	 * @return Returns the direction.
	 */
	public TextDirection getDirection() {
		return direction;
	}

	/**
	 * Method getFirstSubView. This method is mostly useful for view with only
	 * one subview.
	 * 
	 * @return ContainerView : the fist sub view of this view.
	 * @throws IndexOutOfBoundsException
	 *             is there is no first subview
	 */
	public MDCView getFirstSubView() {
		return (MDCView) getSubViews().get(0);
	}

	/**
	 * Returns the view's actual height.
	 * 
	 * @return double
	 */
	public double getHeight() {
		return height;
	}

	/**
	 * returns the height of this view, from the point of view of its contents.
	 * When drawing a view, we work as if it wasn't scaled, so this method
	 * should be used instead of getHeight.
	 * 
	 * @return the height of this view, from the point of view of its contents.
	 */
	public double getInternalHeight() {
		return height / yScale;
	}

	/**
	 * returns the width of this view, from the point of view of its contents.
	 * When drawing a view, we work as if it wasn't scaled, so this method
	 * should be used instead of getwidth.
	 * 
	 * @return the width of this view, from the point of view of its contents.
	 */
	public double getInternalWidth() {
		return width / xScale;
	}

	// Secondary functions

	/**
	 * @return the last subView.
	 */
	public MDCView getLastSubView() {
		if (getNumberOfSubviews() > 0)
			return getSubView(getNumberOfSubviews() - 1);
		else
			return null;
	}

	/**
	 * gets the highest subview's height.
	 * 
	 * @return double
	 */
	public double getMaximalHeightOfSubView() {
		ViewIterator i;
		double result = 0.0;
		i = iterator();
		while (i.hasNext()) {
			MDCView subview = i.next();
			if (result < subview.getHeight())
				result = subview.getHeight();
		}
		return result;
	}

	/**
	 * gets the widest subview's width.
	 * 
	 * @return double
	 */
	public double getMaximalWidthOfSubView() {
		ViewIterator i;
		double result = 0.0;
		i = iterator();
		while (i.hasNext()) {
			MDCView subview = i.next();
			if (result < subview.getWidth())
				result = subview.getWidth();
		}
		return result;
	}

	/**
	 * Returns the model, if any.
	 * 
	 * @return ModelElement
	 */
	public ModelElement getModel() {
		return model;
	}

	public int getNumberOfSubviews() {
		if (subViews == null) {
			return 0;
		} else {
			return subViews.size();
		}
	}

	/**
	 * returns the view which contain this subview. Can return null, if the view
	 * has no parent.
	 * 
	 * @return parent.
	 */
	public MDCView getParent() {
		return parent;
	}

	/**
	 * @return Returns the position.
	 */
	public Point2D.Double getPosition() {
		return position;
	}

	/**
	 * @param i
	 * @return the subview number i.
	 */
	public MDCView getSubView(int i) {
		return (MDCView) subViews.get(i);
	}

	/// @return the positions of the gaps between lines (y) or columns (x), in
	/// the layout system of this view; empty if the view has fewer than two.
	public double[] getSeparators() {
		return separators.clone();
	}

	/// @return the natural length of a zone which fills its line, or NaN if this
	///         view is not one (see [#setNaturalLength]).
	public double getNaturalLength() {
		return naturalLength;
	}

	/// Marks the view of a zone which fills its line, and records its length
	/// before it is stretched by the layout of its parent. The layout of the
	/// parent places the zone at this length, then stretches it again, so that
	/// laying out the text again (after an edit) gives the same result.
	///
	/// @param naturalLength the natural length, frame included, or NaN.
	public void setNaturalLength(double naturalLength) {
		this.naturalLength = naturalLength;
	}

	/// @return true if this is the view of a zone which fills its line.
	public boolean isFilling() {
		return !Double.isNaN(naturalLength);
	}

	public void setSeparators(double[] separators) {
		this.separators = separators.clone();
	}

	/// The area occupied by a subview, in the system used to draw the
	/// subviews of this view (see [#layoutToDrawing(Rectangle2D)]). For a
	/// turned subview, it is the box around the turned view (see
	/// [#getRotationTransform()]).
	///
	/// @param i the index of the subview.
	/// @return the bounds of the subview.
	public Rectangle2D getSubViewBounds(int i) {
		MDCView sub = getSubView(i);
		return layoutToDrawing(new Rectangle2D.Double(sub.getPosition().x, sub.getPosition().y,
				sub.getOuterWidth(), sub.getOuterHeight()));
	}

	/// The rotation of the view in its parent, in degrees, clockwise.
	///
	/// @return the rotation, 0 for none.
	public double getRotation() {
		return rotation;
	}

	/// Turns the view in its parent (used for the zones of a free zone).
	///
	/// The width and height of the view stay its own, unturned ones: they are
	/// what its content and its drawing see. In its parent, the view is
	/// drawn turned around its centre, and occupies the box around the turned
	/// view ([#getOuterWidth()], [#getOuterHeight()]); its position is the one
	/// of that box.
	///
	/// This is not [#setAngle(double)], which turns the content of the view
	/// around its origin, without changing the place it takes.
	///
	/// @param rotation the rotation, in degrees, clockwise; 0 for none.
	public void setRotation(double rotation) {
		this.rotation = rotation;
	}

	/// @return true if the view is turned in its parent.
	public boolean isRotated() {
		return rotation % 360 != 0;
	}

	/// The width the view occupies in its parent: its width, or, for a turned
	/// view, the width of the box around it.
	public double getOuterWidth() {
		return isRotated() ? outerBox().getWidth() : width;
	}

	/// The height the view occupies in its parent: its height, or, for a
	/// turned view, the height of the box around it.
	public double getOuterHeight() {
		return isRotated() ? outerBox().getHeight() : height;
	}

	/// The box around the view, turned around its centre.
	private Rectangle2D outerBox() {
		AffineTransform turn = AffineTransform.getRotateInstance(Math.toRadians(rotation), width / 2, height / 2);
		return turn.createTransformedShape(new Rectangle2D.Double(0, 0, width, height)).getBounds2D();
	}

	/// The transformation from the system of the view, unturned, with its
	/// top-left corner at the origin, to the one of the box it occupies in its
	/// parent (see [#setRotation(double)]): a turn around the centre of the
	/// view, then a translation which brings the top-left corner of the box
	/// to the origin.
	///
	/// It is applied, when drawing or locating, between the translation to
	/// the place of the view in its parent and [#getAffineTransform()].
	///
	/// @return the transformation; the identity if the view isn't turned.
	public AffineTransform getRotationTransform() {
		if (!isRotated()) {
			return new AffineTransform();
		}
		Rectangle2D box = outerBox();
		AffineTransform result = AffineTransform.getTranslateInstance(-box.getMinX(), -box.getMinY());
		result.rotate(Math.toRadians(rotation), width / 2, height / 2);
		return result;
	}

	/// Converts an area from the layout system to the drawing system of this
	/// view's subviews.
	///
	/// The layout always places subviews from left to right. In a
	/// right-to-left view, they are drawn mirrored, across the internal width
	/// of the view. This is the only place where this mirroring is computed.
	/// A view without a direction (not laid out yet) is left-to-right.
	///
	/// @param area an area, as placed by the layout (for instance the
	///        position and size of a subview).
	/// @return the area where it is drawn.
	public Rectangle2D layoutToDrawing(Rectangle2D area) {
		if (direction != TextDirection.RIGHT_TO_LEFT) {
			return area;
		}
		return new Rectangle2D.Double(getInternalWidth() - area.getX() - area.getWidth(), area.getY(),
				area.getWidth(), area.getHeight());
	}

	public List<MDCView> getSubViews() {
		if (subViews == null)
			subViews = new ArrayList<MDCView>();
		return subViews;
	}

	/**
	 * @return double
	 */
	public double getSumOfSubViewsHeights() {
		ViewIterator i;
		double result = 0.0;
		i = iterator();
		while (i.hasNext()) {
			MDCView subview = i.next();
			result += subview.getHeight();
		}
		return result;
	}

	/**
	 * @return double
	 */
	public double getSumOfSubViewsWidths() {
		ViewIterator i;
		double result = 0.0;
		i = iterator();
		while (i.hasNext()) {
			MDCView subview = i.next();
			result += subview.getWidth();
		}
		return result;
	}

	/**
	 * Returns the width of the view.
	 * 
	 * @return double
	 */
	public double getWidth() {
		return width;
	}

	/**
	 * Returns the xScale.
	 * 
	 * @return double
	 */
	public double getXScale() {
		return xScale;
	}

	/**
	 * Returns the yScale.
	 * 
	 * @return double
	 */
	public double getYScale() {
		return yScale;
	}

	public ViewIterator iterator() {
		return new ViewIterator(this, getSubViews().listIterator());
	}

	public ViewIterator iterator(int idx) {
		return new ViewIterator(this, getSubViews().listIterator(idx));
	}

	/**
	 * @param idx
	 */
	public void remove(int idx) {
		MDCView subv = getSubView(idx);
		subv.parent = null;
		subViews.remove(idx);
		fixSlibingsAt(idx - 1);
		fixSlibingsAt(idx);
	}

	public void remove(int a, int b) {
		for (int i = b - 1; i >= a; i--) {
			MDCView subv = getSubView(i);
			subv.parent = null;
			subv.next = null;
			subv.previous = null;
			subViews.remove(i);
		}
		fixSlibingsAt(a - 1);
		fixSlibingsAt(a);
	}

	// ********************************************************************************************************************
	// Auxiliary methods for manipulating views and organizing subviews.

	/**
	 * @param i
	 * @param subv
	 */
	public void replaceSubView(int i, MDCView subv) {
		subViews.set(i, subv);
		fixSlibingsAt(i - 1);
		fixSlibingsAt(i);
		fixSlibingsAt(i + 1);
		subv.parent = this;
	}

	/**
	 * Sets the view's internal scale. This method changes the view's
	 * dimensions. Sets the scale.
	 * 
	 * @param scale
	 *            The scale to set
	 */
	public void reScale(double scale) {
		double oldXScale = xScale;
		double oldYScale = yScale;
		// affineTransform = null;
		this.xScale = scale * oldXScale;
		this.yScale = scale * oldYScale;
		width = width * scale;
		height = height * scale;
	}

	/**
	 * resets a view's dimensions, scale, internal starting point... doesn't
	 * modify the external position information.
	 */
	public void reset() {
		setWidth(0.0);
		setHeight(0.0);
		setModel(model);
		xScale = 1.0;
		yScale = 1.0;
		angle = 0.0;
		rotation = 0.0;
		height = 0.0;
		width = 0.0;
		xStretchable = false;
		yStretchable = false;
		// affineTransform = null;
	}

	/**
	 * Resets all information position for this view to 0.
	 * 
	 */
	public void resetPos() {
		position.x = 0;
		position.y = 0;
	}

	/**
	 * Ensures the height for this view is lesser than maxHeight, by setting the
	 * scale accordingly if necessary.
	 * 
	 * @param maxHeight
	 *            the maximum height for this view element. 0 means no limit.
	 * 
	 */
	public void scaleForMaxHeight(double maxHeight) {
		if (maxHeight == 0.0)
			return;
		if (getHeight() > maxHeight) {
			double sc = maxHeight / getHeight();
			reScale(sc);
		}
	}

	/**
	 * Ensures the width for this view is lesser than maxWidth, by setting the
	 * scale accordingly if necessary.
	 * 
	 * @param maxWidth
	 *            the maximum width for this view element. 0 means no limit.
	 * 
	 */
	public void scaleForMaxWidth(double maxWidth) {
		if (maxWidth == 0.0)
			return;
		if (getWidth() > maxWidth) {
			double sc = maxWidth / getWidth();
			reScale(sc);
		}
	}

	/**
	 * Method scaleSubViewsToWidth.
	 * 
	 * @param maxWidth
	 *            : the maximum width allowed for the subviews
	 */

	public void scaleSubViewsToWidth(double maxWidth) {
		ViewIterator i = iterator();
		while (i.hasNext()) {
			MDCView subView = i.next();
			subView.scaleForMaxWidth(maxWidth);
		}
	}

	public void scaleSubViewToHeight(double maxHeight) {
		ViewIterator i = iterator();
		while (i.hasNext()) {
			MDCView subView = i.next();
			subView.scaleForMaxHeight(maxHeight);
		}
	}

	/**
	 * Uniformally scale the view so that it fit inside the desired dimensions.
	 * Does nothing if the view is already small enough.
	 * 
	 * @param wantedWidth
	 * @param wantedHeight
	 */
	public void scaleToFitDimensions(double wantedWidth, double wantedHeight) {
		if (getWidth() < wantedWidth && getHeight() < wantedHeight)
			return;
		double zoneScaleW = 1;
		double zoneScaleH = 1;
		if (getWidth() != 0)
			zoneScaleW = wantedWidth / getWidth();
		if (getHeight() != 0)
			zoneScaleH = wantedHeight / getHeight();
		xScale = yScale = Math.min(zoneScaleH, zoneScaleW);
		width = width * xScale;
		height = height * yScale;
	}

	/**
	 * scale the view horizontally, so that is content fills the width passed as
	 * argument. The vertical scale remains unchanged.
	 * 
	 * @param w
	 *            : the target width
	 */
	public void scaleToWidth(double w) {
		if (getInternalWidth() != 0) {
			xScale = w / getInternalWidth();
			width = w;
		} else {
			xScale = 1;
			width = w;
		}
	}

	/**
	 * Sets the angle.
	 * 
	 * @param angle
	 *            The angle to set
	 */
	public void setAngle(double angle) {
		// affineTransform = null;
		this.angle = angle;
	}

	/**
	 * Sets the horizontal relative position.
	 * 
	 * @param deltaBaseX
	 *            The deltaBaseX to set.
	 * @see #getDeltaBaseX()
	 */
	public void setDeltaBaseX(double deltaBaseX) {
		this.deltaBaseX = deltaBaseX;
	}

	/**
	 * Sets the vertical relative position.
	 * 
	 * @param deltaBaseY
	 *            The deltaBaseY to set.
	 * @see #getDeltaBaseX()
	 */
	public void setDeltaBaseY(double deltaBaseY) {
		this.deltaBaseY = deltaBaseY;
	}

	/**
	 * @param direction
	 *            The direction to set.
	 */
	public void setDirection(TextDirection direction) {
		this.direction = direction;
	}

	/// @return the orientation of the text this view belongs to, or `null` if
	///         the view is not laid out yet.
	public TextOrientation getOrientation() {
		return orientation;
	}

	public void setOrientation(TextOrientation orientation) {
		this.orientation = orientation;
	}

	/**
	 * Sets the view's height to h.
	 * 
	 * @param h
	 *            The h to set
	 */
	public void setHeight(double h) {
		this.height = h;
	}

	/**
	 * Sets the model.
	 * 
	 * @param model
	 *            The model to set
	 */
	public final void setModel(ModelElement model) {
		this.model = model;
	}

	/**
	 * @param position
	 *            The position to set.
	 */
	public void setPosition(Point2D.Double position) {
		this.position = position;
	}

	/**
	 * Sets the height of all subviews of this view to the view's height, if
	 * possible.
	 */
	public void setSubViewsToHeight() {
		double tmph = getInternalHeight();
		for (ViewIterator it = iterator(); it.hasNext();) {
			MDCView subv = it.next();
			if (subv.getModel() instanceof SubCadrat) {
				subv.setHeight(tmph);
				subv.distributeFromTopToBottom();
			}
		}
		stickSubViewsTo(ViewSide.BOTTOM);
	}

	/**
	 * Sets the width of the view. This takes scaling into account. The size of
	 * the scaled view will be w.
	 * 
	 * @param w
	 *            The width of this view.
	 */

	public void setWidth(double w) {
		this.width = w;
	}

	/**
	 * Sets the xScale. This is the scale applied to the internal elements of
	 * this view. Doesn't change the view's external dimensions.
	 * 
	 * @param xScale
	 *            The xScale to set
	 */
	public void setXScale(double xScale) {
		// affineTransform = null;
		this.xScale = xScale;
	}

	/**
	 * Sets the yScale. This is the scale applied to the internal elements of
	 * this view. Doesn't change the view's external dimensions.
	 * 
	 * @param yScale
	 *            The yScale to set
	 */
	public void setYScale(double yScale) {
		// affineTransform = null;
		this.yScale = yScale;
	}

	/**
	 * @param skip
	 *            skip betweens subviews. Distribute subviews vertically,
	 *            beginning from the top. The subview's scales and shape doesn't
	 *            change, and they don't fill the available space.
	 */

	public void stackTop(double skip) {
		ViewIterator i = iterator();
		double y = 0;
		while (i.hasNext()) {
			MDCView v = i.next();
			v.resetPos();
			v.getPosition().y = y;
			y += v.getHeight() + skip;
		}
		fitToSubViews(true);
	}

	/**
	 * stick the subviews to one side of this view.
	 * 
	 * @param side
	 *            a ViewSide
	 * 
	 */
	public void stickSubViewsTo(ViewSide side) {
		ViewIterator i = iterator();

		while (i.hasNext()) {
			MDCView subView = (MDCView) i.next();

			if (side.equals(ViewSide.BOTTOM)) {
				subView.getPosition().y = getInternalHeight()
						- subView.getHeight();
			} else if (side.equals(ViewSide.TOP)) {
				subView.getPosition().y = 0;
			} else if (side.equals(ViewSide.END)) {
				subView.getPosition().x = getWidth() - subView.getWidth();
			} else {
				// viewside.start
				subView.getPosition().x = 0;
			}
		}
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see java.lang.Object#toString()
	 */
	public String toString() {
		StringBuffer b = new StringBuffer("[v ");
		b.append(model.getClass());
		if (model instanceof Hieroglyph) {
			Hieroglyph hie = (Hieroglyph) model;
			b.append("(" + hie.getCode() + ")");
		}
		b.append(" w :");
		b.append(width);
		b.append(" h :");
		b.append(height);
		b.append("position : ");
		b.append(getPosition());
		b.append("direction : " + direction.toString());
		b.append(" s :");
		b.append(xScale);
		b.append(" r :");
		b.append(angle);
		if (rotation != 0) {
			b.append(" rotation: ");
			b.append(rotation);
		}
		if (deltaBaseX != 0) {
			b.append(" deltax: ");
			b.append(deltaBaseX);
		}
		if (deltaBaseY != 0) {
			b.append(" deltay: ");
			b.append(deltaBaseY);
		}
		if (subViews != null) {
			b.append(" ");
			b.append(subViews.toString());
		}
		b.append("]");
		return b.toString();
	}

	/**
	 * Returns the next view on the same level, if any ; else returns null.
	 * 
	 * @return a view
	 */
	public MDCView getNext() {
		return next;
	}

	/**
	 * Returns the previous view on the same level, if any; else returns null.
	 * 
	 * @return Returns a view
	 */
	public MDCView getPrevious() {
		return previous;
	}

	/**
	 * Tells if the next slibing view, as placed, can be considered as
	 * horizontally adjacent to this one.
	 * <p>
	 * Useful for shading and the like.
	 * 
	 * @return a boolean
	 */
	public boolean nextIsHorizontallyAdjacent() {
		return (next != null && next.getPosition().y < getPosition().y
				+ getHeight());
	}

	/**
	 * True if this view can be stretched to accomodate a larger width (default
	 * : false).
	 * 
	 * @return Returns the xStretchable.
	 */
	public boolean isXStretchable() {
		return xStretchable;
	}

	/**
	 * @param stretchable
	 *            The xStretchable to set.
	 */
	public void setXStretchable(boolean stretchable) {
		xStretchable = stretchable;
	}

	/**
	 * True if this view can be stretched to accomodate a larger height (default
	 * : false).
	 * 
	 * @return Returns the yStretchable.
	 */
	public boolean isYStretchable() {
		return yStretchable;
	}

	/**
	 * @param stretchable
	 *            The yStretchable to set.
	 */
	public void setYStretchable(boolean stretchable) {
		yStretchable = stretchable;
	}

	/**
	 * Compute a view size, given the current transformations.
	 * @param transform
	 * @return
	 */
	public Dimension transformedDimensions(AffineTransform transform) {
		// Compute the picture size.
		Point2D topLeft = new Point2D.Double();
		Point2D bottomRight = new Point2D.Double();
		Dimension viewDimension;
		transform.transform(new Point2D.Double(0, 0), topLeft);
		transform.transform(
				new Point2D.Double(getWidth(), getHeight()), bottomRight);
		int computedWidth = (int) Math.ceil(bottomRight.getX() - topLeft.getX());
		int computedHeight = (int) Math.ceil(bottomRight.getY() - topLeft.getY());
		viewDimension= new Dimension(computedWidth, computedHeight);
		return viewDimension;
	}

}