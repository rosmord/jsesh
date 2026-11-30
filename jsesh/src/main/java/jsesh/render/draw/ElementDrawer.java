package jsesh.render.draw;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import jsesh.render.style.JSeshStyle;
import jsesh.render.style.ShadingMode;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.AbsoluteGroup;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.BasicItemList;
import jsesh.model.Cadrat;
import jsesh.model.Cartouche;
import jsesh.model.HBox;
import jsesh.model.HRule;
import jsesh.model.Hieroglyph;
import jsesh.model.Ligature;
import jsesh.model.LineBreak;
import jsesh.model.ModelElement;
import jsesh.model.ModelElementVisitor;
import jsesh.model.Modifier;
import jsesh.model.ModifiersList;
import jsesh.model.Insert;
import jsesh.model.Kerning;
import jsesh.model.Overwrite;
import jsesh.model.Stack;
import jsesh.model.PageBreak;
import jsesh.model.Philology;
import jsesh.model.SubCadrat;
import jsesh.model.Superscript;
import jsesh.model.AbsoluteTab;
import jsesh.model.RunningAnnotation;
import jsesh.model.Tab;
import jsesh.model.HieroglyphicText;
import jsesh.model.TopItemState;
import jsesh.model.Picture;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.view.MDCView;

/**
 * This file is free Software 
 * under the GNU LESSER GENERAL PUBLIC LICENCE.
 * 
 * 
 * (c) Serge Rosmorduc
 * @author Serge Rosmorduc
 *
 */

/**
 * Object responsible for drawing the basic elements from a text.
 * 
 * It doesn't need to deal at all with sub-elements.
 * 
 * Note that it's called twice for each element, once with postfix= true, the
 * other with posfix=false. Normally, you should draw in only one of these two
 * cases. So the actual drawing methods might look like this one :
 * 
 * <pre>
 * public void visitAlphabeticCharacter(AlphabeticCharacter c) {
 * 	if (!postfix)
 * 		return;
 * 	g.setFont(getJSeshStyle().fonts().getFont(c.getScript()));
 * 	g.drawString(c.getDisplayString(...), 0, g.getFontMetrics().getAscent());
 * }
 * </pre>
 * 
 */

public abstract class ElementDrawer implements ModelElementVisitor {

	/**
	 * True if the drawer is being called after the sub elements have been
	 * drawn, and false if it's being called before.
	 * 
	 * <p>
	 * For each element, the method drawElement will be called twice, once with
	 * posfix= true, the other with postfix= false. Normally, drawing should
	 * take place only in one of the two cases.
	 */
	protected boolean postfix;

	private JSeshRenderContext renderContext;

	private JSeshTechRenderContext techRenderContext;

	private boolean shadeAfter = true;

	private TopItemState drawingState;
	private boolean underlined;
	private double underlineExtendLeft;
	private double underlineExtendRight;

	/**
	 * The Graphic context we draw on.
	 */
	protected Graphics2D g;

	/**
	 * The view we are currently drawing.
	 */

	protected MDCView currentView;

	protected TextOrientation currentTextOrientation;

	protected TextDirection currentTextDirection;

	private PageCoordinateSystem pageCoordinateSystem = new PageCoordinateSystem();

	/// Are kerning operators drawn as marks? Meant for editors only: false by default,
	/// so that printing and exports never show them.
	private boolean showKerningMarks = false;

	public boolean isShowKerningMarks() {
		return showKerningMarks;
	}

	public void setShowKerningMarks(boolean showKerningMarks) {
		this.showKerningMarks = showKerningMarks;
	}

	/// Are explicit line breaks drawn as marks? Meant for editors only: false by default,
	/// so that printing and exports never show them.
	private boolean showLineBreakMarks = false;

	public boolean isShowLineBreakMarks() {
		return showLineBreakMarks;
	}

	public void setShowLineBreakMarks(boolean showLineBreakMarks) {
		this.showLineBreakMarks = showLineBreakMarks;
	}

	/// Are the limits of zones drawn? Meant for editors only: false by default,
	/// so that printing and exports never show them (a zone's own frame is
	/// always drawn).
	private boolean showZoneLimits = false;

	public boolean isShowZoneLimits() {
		return showZoneLimits;
	}

	public void setShowZoneLimits(boolean showZoneLimits) {
		this.showZoneLimits = showZoneLimits;
	}

	/// The zone whose limits are drawn in a different colour (when
	/// [#isShowZoneLimits()]), typically the one where an editor's cursor stands.
	/// Null for none.
	private Zone highlightedZone = null;

	public Zone getHighlightedZone() {
		return highlightedZone;
	}

	public void setHighlightedZone(Zone highlightedZone) {
		this.highlightedZone = highlightedZone;
	}

	/// Are the dynamic tabs (`%tab`) drawn, with their stop index? Meant for
	/// editors only: false by default, so that printing and exports never
	/// show them.
	private boolean showTabs = false;

	public boolean isShowTabs() {
		return showTabs;
	}

	public void setShowTabs(boolean showTabs) {
		this.showTabs = showTabs;
	}



	/// Computes the annotations of each sign, for outputs which can store
	/// them (SVG). Null (the default) for no annotation.
	private SignAnnotator signAnnotator = null;

	public SignAnnotator getSignAnnotator() {
		return signAnnotator;
	}

	/// Sets the annotator for signs.
	///
	/// When it's not null, each real sign is drawn with the rendering hint
	/// `SVGGroupHints.KEY_GROUP_ATTRIBUTES` (from jvectclipboard) set to its
	/// annotations. Only the SVG output uses it.
	///
	/// @param signAnnotator the annotator, or null for none.
	public void setSignAnnotator(SignAnnotator signAnnotator) {
		this.signAnnotator = signAnnotator;
	}

	/**
	 * Initialize the drawer before drawing the text. This method is called once
	 * before drawing a whole MDC text. implementations of ElementDrawer can
	 * override this method ; if so, they should call
	 * super.prepareDrawing(jseshStyle) at some time.
	 * 
	 * @param jseshStyle
	 *            TODO
	 */

	public void prepareDrawing(JSeshRenderContext renderContext, JSeshTechRenderContext techRenderContext) {
		this.renderContext = renderContext;
		this.techRenderContext = techRenderContext;
	}

	/// Changes the render context while drawing, for the content of a zone,
	/// which has its own settings.
	///
	/// @param renderContext the context to use from now on.
	public void setRenderContext(JSeshRenderContext renderContext) {
		this.renderContext = renderContext;
	}

	/**
	 * free some ressources used by ElementDrawer. called after the text has
	 * been drawn. Implementations can override this method, but should call
	 * super.cleanup() in this case.
	 * 
	 */
	public void cleanup() {
		this.renderContext = null;
	}

	/**
	 * Draws the element part of a view on the Graphics element specified
	 * before.
	 * 
	 * The graphic context is garanteed to be restored to its former value after
	 * a call to drawElement. So, in most cases, it's safe if the actual drawing
	 * methods modify g ; they don't need to restore it.
	 * 
	 * @param e
	 *            : the view to draw.
	 * @param g
	 *            : the graphics to draw to.
	 * @param postfix
	 *            : this boolean indicates if the method is being called after
	 *            the subelements have been drawn.
	 * @see ElementDrawer#postfix
	 */

	public void drawElement(MDCView e, Graphics2D g, boolean postfix) {
		JSeshStyle jseshStyle = renderContext.jseshStyle();
		ModelElement elt = e.getModel();
		this.postfix = postfix;
		if (elt == null)
			return;
		currentView = e;
		// Inside a zone, the direction and orientation may differ from the
		// document's: the view knows them.
		currentTextDirection = e.getDirection() != null ? e.getDirection() : jseshStyle.options().textDirection();
		currentTextOrientation = e.getOrientation() != null ? e.getOrientation()
				: jseshStyle.options().textOrientation();
		this.g = g;
		elt.accept(this);
                currentView= null;
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitAlphabeticCharacter(jsesh.model.AlphabeticCharacter)
	 */
	abstract public void visitAlphabeticCharacter(AlphabeticCharacter c);

	/// Comments are not drawn.
	@Override
	public void visitComment(jsesh.model.MdcComment c) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitBasicItemList(jsesh.model.BasicItemList)
	 */
	public void visitBasicItemList(BasicItemList l) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitCadrat(jsesh.model.Cadrat)
	 */
	public void visitCadrat(Cadrat c) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitCartouche(jsesh.model.Cartouche)
	 */
	public abstract void visitCartouche(Cartouche c);

	/**
	 * @see jsesh.model.ModelElementVisitor#visitHBox(jsesh.model.HBox)
	 */
	public void visitHBox(HBox b) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitHieroglyph(jsesh.model.Hieroglyph)
	 */
	abstract public void visitHieroglyph(Hieroglyph h);

	/**
	 * @see jsesh.model.ModelElementVisitor#visitHRule(jsesh.model.HRule)
	 */
	abstract public void visitHRule(HRule h);

	/**
	 * @see jsesh.model.ModelElementVisitor#visitLigature(jsesh.model.Ligature)
	 */
	public void visitLigature(Ligature l) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitLineBreak(jsesh.model.LineBreak)
	 */
	public void visitLineBreak(LineBreak b) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitModifier(jsesh.model.Modifier)
	 */
	public void visitModifier(Modifier mod) {
		// This method intentionnaly left blank.
		// Could be changed if line breaks are supposed to be drawn
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitModifierList(jsesh.model.ModifiersList)
	 */
	public void visitModifierList(ModifiersList l) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitOverwrite(jsesh.model.Overwrite)
	 */
	public void visitOverwrite(Overwrite o) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitInsert(jsesh.model.Insert)
	 */
	public void visitInsert(Insert insert) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitStack(jsesh.model.Stack)
	 */
	public void visitStack(Stack stack) {
		// This method intentionnaly left blank.
	}

	public void visitKerning(Kerning kerning) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitPageBreak(jsesh.model.PageBreak)
	 */
	public void visitPageBreak(PageBreak b) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitPhilology(jsesh.model.Philology)
	 */
	abstract public void visitPhilology(Philology p);

	/**
	 * @see jsesh.model.ModelElementVisitor#visitSubCadrat(jsesh.model.SubCadrat)
	 */
	public void visitSubCadrat(SubCadrat c) {
		// This method intentionnaly left blank.
	}

	/**
	 * @see jsesh.model.ModelElementVisitor#visitSuperScript(jsesh.model.Superscript)
	 */
	abstract public void visitSuperScript(Superscript s);

	/**
	 * @see jsesh.model.ModelElementVisitor#visitAbsoluteTab(jsesh.model.AbsoluteTab)
	 */
	public void visitAbsoluteTab(AbsoluteTab t) {
		// This method intentionnaly left blank.
	}

	@Override
	public void visitTab(Tab t) {
		// Nothing to draw (yet: the tabs will be shown when "view tabs" is on).
	}

	@Override
	public void visitRunningAnnotation(RunningAnnotation a) {
		// Nothing to draw by default.
	}
	
	/**
	 * @see jsesh.model.ModelElementVisitor#visitHieroglyphicText(jsesh.model.HieroglyphicText)
	 */
	public void visitHieroglyphicText(HieroglyphicText t) {
		// This method intentionnaly left blank.
	}

	public void visitZone(Zone zone) {
		// This method intentionnaly left blank.
	}

	public void visitZoneContent(ZoneContent content) {
		// This method intentionnaly left blank.
	}

	public void visitPicture(Picture picture) {
		// This method intentionnaly left blank.
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see
	 * jsesh.model.ModelElementVisitor#visitAbsoluteGroup(jsesh.model
	 * .AbsoluteGroup)
	 */
	public void visitAbsoluteGroup(AbsoluteGroup g) {
		// This method intentionnaly left blank.
	}


	/**
	 * @return the current drawing state.
	 */
	public TopItemState getDrawingState() {
		return drawingState;
	}

	/**
	 * Sets the current state for drawing (in red, shade ?).
	 * 
	 * @param state
	 */
	public void setDrawingState(TopItemState state) {
		drawingState = state;
	}

	/// Asks for the next view drawn to be underlined (the "underline for red"
	/// convention, see [jsesh.render.style.PaintingSpecifications#underlineRed()]).
	/// The line goes below the view, and may extend sideways, to join the line
	/// of a neighbouring underlined view.
	///
	/// @param underlined is the next view underlined?
	/// @param extendLeft how far the line extends to the left of the view.
	/// @param extendRight how far the line extends to the right of the view.
	public void setUnderline(boolean underlined, double extendLeft, double extendRight) {
		this.underlined = underlined;
		this.underlineExtendLeft = extendLeft;
		this.underlineExtendRight = extendRight;
	}

	/// @return true if the view being drawn is underlined.
	protected boolean isUnderlined() {
		return underlined;
	}

	/// @return how far the underline extends to the left of the view.
	protected double getUnderlineExtendLeft() {
		return underlineExtendLeft;
	}

	/// @return how far the underline extends to the right of the view.
	protected double getUnderlineExtendRight() {
		return underlineExtendRight;
	}

	public boolean isPaged() {
		JSeshStyle jseshStyle = renderContext.jseshStyle();
		return jseshStyle.options().paged();
	}

	public boolean isShadeAfter() {
		JSeshStyle jseshStyle = renderContext.jseshStyle();
		// shading lines are always drawn after the rest of the cadrat.
		return shadeAfter
				|| jseshStyle.painting().shadingStyle().equals(
						ShadingMode.LINE_HATCHING);
	}

	/**
	 * If ShadeAfter is true, the shading should be drawn <em>after</em> the
	 * shaded elements. For systems which support transparency, shadeAfter at
	 * <code>true</code> might be a good choice. Older systems (in the present
	 * case, wmf), should use shadeAfter= false.
	 * 
	 * @param shadeAfter
	 */
	public void setShadeAfter(boolean shadeAfter) {
		this.shadeAfter = shadeAfter;
	}

	/**
	 * Sets the coordinate system relative to the original device we are drawing to.
	 * <p>This is useful, for instance, to get a regular hatching on the page, or, if one
	 * wants a line to have exactly the same width, current transform notwithstanding.
	 * @param pageCoordinateSystem
	 * @see #getTransformToPageCoordinates(Graphics2D)
	 */
	public void setPageCoordinateSystem(
			PageCoordinateSystem pageCoordinateSystem) {
		this.pageCoordinateSystem = pageCoordinateSystem;
	}

	/**
	 * Compute a transform from the current local coordinates to the global page
	 * coordinates. If we have a shape in a local (translated, reduced, etc...)
	 * system, we might want to compute it in the original page coordinates (for
	 * instance if we need to layout things on a fixed grid in page space).
	 * 
	 * @return
	 */
	public AffineTransform getTransformToPageCoordinates(Graphics2D g) {
		return pageCoordinateSystem.getTransformToPageCoordinates(g);
	}

	public PageCoordinateSystem getPageCoordinateSystem() {
		return pageCoordinateSystem;
	}

	/**
	 * Access to the render context by the subclasses.
	 * @return
	 */
	protected JSeshRenderContext getRenderContext() {
		return renderContext;
	}

	protected JSeshTechRenderContext getTechRenderContext() {
		return techRenderContext;
	}

	/**
	 * Access to the JSeshStyle by the subclasses.
	 * @return
	 */
	protected JSeshStyle getJSeshStyle() {
		return renderContext.jseshStyle();
	}

}
