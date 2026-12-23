package jsesh.render.layout;

import java.awt.Font;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Dimension2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.CubicCurve2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.elements.cartouche.CartoucheLoopHelper;
import jsesh.render.elements.cartouche.HwtSquareHelper;
import jsesh.render.style.GeometrySpecification;
import jsesh.render.style.JSeshStyle;
import jsesh.glyphs.shape.HorizontalGravity;
import jsesh.glyphs.shape.LigatureZone;
import jsesh.glyphs.shape.VerticalGravity;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;
import jsesh.sharedvocabulary.KerningAxis;
import jsesh.document.pictures.SvgPicture;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.AbsoluteGroup;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.BasicItemList;
import jsesh.model.Cadrat;
import jsesh.model.Cartouche;
import jsesh.model.ComplexLigature;
import jsesh.model.HBox;
import jsesh.model.HRule;
import jsesh.model.Hieroglyph;
import jsesh.model.Insert;
import jsesh.model.Kerning;
import jsesh.model.HorizontalListElement;
import jsesh.model.Ligature;
import jsesh.model.LineBreak;
import jsesh.model.MarginNote;
import jsesh.model.TextBlock;
import jsesh.model.MdcComment;
import jsesh.model.ModelElement;
import jsesh.model.ModelElementAdapter;
import jsesh.model.Modifier;
import jsesh.model.ModifiersList;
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
import jsesh.model.Picture;
import jsesh.model.PictureParameters;
import jsesh.model.TopItem;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.model.ZoneParameters;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.elements.HieroglyphDrawer;
import jsesh.render.layout.insert.InsertPlacer;
import jsesh.render.layout.insert.InsertionFitter;
import jsesh.render.layout.insert.Kerner;
import jsesh.render.layout.insert.ViewOutlineExtractor.Spaces;
import jsesh.render.layout.insert.ViewOutlineExtractor;
import jsesh.render.elements.PhilologyHelper;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewIterator;

/// Instances of this class are responsible for computing the position and
/// dimensions of view elements.
///
/// Not a long-lived object. Throw after usage.
///
/// **This class should probably not be part of the visible API of JSesh.**
///
/// A layout can change a view's width and height and it can also change the
/// subview positions and scales.
///
/// **Important**: layout does just that -- layout -- and does in no way create
/// view elements. [MDCView] element creation is the task of
/// [jsesh.render.view.ViewBuilder].
///
/// Note that layout is not supposed to be called recursively. The recursion is
/// done through [jsesh.render.view.ViewBuilder].
///
/// When layout is called on a view, the following conditions can be supposed
/// to be fulfilled:
///
/// - the subviews for the current view exist;
/// - layout has already been called on these subviews.
///
/// The visitor you write should do the following:
///
/// - compute and set the current view's dimensions (using the subviews and the
///   associated element);
/// - set the scale and position of the subviews;
/// - it is possible to change the scale of the current view.
///
/// However, the position of the current view is supposed to be set from its
/// parent view, so don't change it.
///
/// @author Serge Rosmorduc
public class Layout {

	/// The view which is currently built.
	private MDCView currentView;

	private JSeshRenderContext renderContext = null;
	private JSeshTechRenderContext techRenderContext;
	private HieroglyphDrawer hieroglyphsDrawer;

	/// If true, small signs are currently centered. This variable may change during
	/// layout (for instance, become true in cartouches).
	private boolean centerSigns = false;

	/// Current text orientation : columns or lines. This variable may change during
	/// layout.

	private TextOrientation currentTextOrientation;

	/// Current text direction. This variable may change during layout.
	private TextDirection currentTextDirection;

	private boolean inAbsoluteGroup = false;

	/// The contexts of the enclosing zones, saved while the content of a zone
	/// is laid out with its own context (see [#preLayoutHook(MDCView)]).
	private final Deque<SavedZoneState> savedZoneStates = new ArrayDeque<>();

	private record SavedZoneState(JSeshRenderContext renderContext, TextOrientation orientation,
			TextDirection direction, boolean centerSigns) {
	}

	/// The lengths given by their parents to the zones which fill their line,
	/// while they are laid out again (see [#fillZone(MDCView, double)]): the
	/// outer length (frame included) along the lines of the parent.
	private final Map<Zone, Double> forcedLengths = new IdentityHashMap<>();

	/// Builds the view of a model element and of its descendants with this
	/// layout, in its current state (see [#setSubViewBuilder(Function)]).
	private Function<ModelElement, MDCView> subViewBuilder;

	/// Gives the layout a way to build the view of a part of the model, in the
	/// middle of a layout. It is needed by the zones which fill their line:
	/// their content is built again once their parent knows their length.
	/// Without it, they keep their natural size.
	///
	/// @param subViewBuilder builds the view of an element and of its
	///        descendants, calling the hooks and [#layout(MDCView)] of this
	///        layout (see `jsesh.render.view.ViewBuilder`).
	public void setSubViewBuilder(Function<ModelElement, MDCView> subViewBuilder) {
		this.subViewBuilder = subViewBuilder;
	}

	/// compute the view size (width and height). If the view has subviews, layout
	/// should compute their position in the parent view and scale them if required.
	/// Note that layout is *not* a recursive function : when a view is built,
	/// its subviews have already been processed by another call to layout. The
	/// embedded variable is used to specify that this view corresponds to an element
	/// that doesn't appears on the upper levels of the text. For instance, it will
	/// be true for a cadrat, but false when this cadrat is embedded within another
	/// cadrat. In fact that's the main use of this variable, as spacing can be quite
	/// different (specially in columns).
	final public void layout(MDCView view) {
		currentView = view;
		commonLayoutHook();
		LayoutAux visitor = new LayoutAux();
		// Actual layout :
		view.getModel().accept(visitor);
		// Reset everything, to avoid keeping unnecessary references.
		currentView = null;
	}

	public boolean isCenterSigns() {
		return centerSigns;
	}

	public void setCenterSigns(boolean centerSigns) {
		this.centerSigns = centerSigns;
	}

	/// This method is called before anything is done on the view. Most notably, it's
	/// called before the subviews are built. It might be used when the layout of the
	/// internal elements depends on their container.
	///
	/// It can also be used for things which should be done to all views.
	///
	/// Currently, its main actual use is to change the sign centering preferences
	/// when laying out a cadrat.
	public void preLayoutHook(MDCView view) {
		if (view.getModel() instanceof Cartouche) {
			centerSigns = true;
		} else if (view.getModel() instanceof AbsoluteGroup) {
			inAbsoluteGroup = true;
		} else if (view.getModel() instanceof ZoneContent content
				&& content.getParent() instanceof TextBlock block) {
			// The content of a zone, and everything in it, is laid out with the
			// zone's own settings, until postLayoutHook.
			savedZoneStates.push(new SavedZoneState(renderContext, currentTextOrientation, currentTextDirection,
					centerSigns));
			Double forced = forcedLengths.get(block);
			if (forced == null) {
				renderContext = zoneRenderContext(renderContext, block.getParameters());
			} else {
				// A zone which fills its line is laid out as if it had this
				// length as width (or height).
				double inner = forcedInnerLength(block.getParameters(), forced, renderContext.jseshStyle());
				renderContext = currentTextOrientation.isHorizontal()
						? renderContext.forZone(block.getParameters(), inner, Double.NaN)
						: renderContext.forZone(block.getParameters(), Double.NaN, inner);
			}
			currentTextOrientation = renderContext.jseshStyle().options().textOrientation();
			currentTextDirection = renderContext.jseshStyle().options().textDirection();
			centerSigns = renderContext.jseshStyle().options().smallSignCentered();
		}
	}

	/// Called after layout, for cleanup of code from preLayoutHook.
	public void postLayoutHook(MDCView result) {
		if (result.getModel() instanceof ZoneContent && !savedZoneStates.isEmpty()) {
			SavedZoneState saved = savedZoneStates.pop();
			renderContext = saved.renderContext();
			currentTextOrientation = saved.orientation();
			currentTextDirection = saved.direction();
			centerSigns = saved.centerSigns();
		}
	}

	/// The context in which the content of a zone is laid out (see
	/// [JSeshRenderContext#forZone(ZoneParameters)]).
	///
	/// @param parent the context of the enclosing zone (or text).
	/// @param p the settings of the zone.
	/// @return the context for the content of the zone.
	public static JSeshRenderContext zoneRenderContext(JSeshRenderContext parent, ZoneParameters p) {
		return parent.forZone(p);
	}

	/// The unit of the lengths of [ZoneParameters]: one percent of the unit of
	/// the document (the height of a quadrat).
	public static double zoneLengthUnit(JSeshStyle style) {
		return style.geometry().percentUnit();
	}

	/// The length of the content of a zone, before its scale, when the zone
	/// has a given outer length.
	///
	/// @param p the settings of the zone.
	/// @param outerLength the length of the zone, frame included.
	/// @param parentStyle the style of the parent of the zone.
	private static double forcedInnerLength(ZoneParameters p, double outerLength, JSeshStyle parentStyle) {
		double padding = p.frame() ? zoneFramePadding(parentStyle) : 0.0;
		return Math.max(0.0, outerLength - 2 * padding) / p.scaleFactor();
	}

	/// The cartouche which fills its tab cell or line (`<-ra->[fill]`), if the
	/// model is a quadrat made of it alone.
	///
	/// The view of such a quadrat is a filling view (see [FillLayout]).
	///
	/// @param model any model element.
	/// @return the filling cartouche, or null.
	static Cartouche fillingCartouche(ModelElement model) {
		if (model instanceof Cadrat cadrat) {
			return cadrat.loneCartouche().filter(Cartouche::isFill).orElse(null);
		}
		return null;
	}

	/// Lays out again a view which fills its line, at the length given by its
	/// parent (see [ZoneFiller]). It is either a zone, or a quadrat made of a
	/// cartouche which fills (see [#fillingCartouche(ModelElement)]).
	///
	/// The content of a zone is built again, as if the zone had this length as
	/// `width` (or `height`, in a parent in columns). A cartouche is stretched
	/// along the lines, and its content is justified. It is called by the
	/// layout of the parent, once all its lines are placed. The state of the layout
	/// is then the one of the parent, which is the state in which the view was
	/// built.
	///
	/// @param zoneView the view of the zone or of the quadrat.
	/// @param length its new length, frame included; if it is not larger than
	///        its natural length, the view gets back its natural size.
	private void fillZone(MDCView zoneView, double length) {
		if (subViewBuilder == null) {
			return;
		}
		if (fillingCartouche(zoneView.getModel()) != null) {
			fillCartouche(zoneView, length);
			return;
		}
		if (!(zoneView.getModel() instanceof Zone zone)) {
			return;
		}
		double natural = zoneView.getNaturalLength();
		boolean stretched = length > natural + FillLayout.EPSILON;
		MDCView savedView = currentView;
		boolean savedCenterSigns = centerSigns;
		centerSigns = renderContext.jseshStyle().options().smallSignCentered();
		if (stretched) {
			forcedLengths.put(zone, length);
		}
		try {
			zoneView.replaceSubView(0, subViewBuilder.apply(zone.getContent()));
			layout(zoneView);
		} finally {
			forcedLengths.remove(zone);
			currentView = savedView;
			centerSigns = savedCenterSigns;
		}
		zoneView.setNaturalLength(natural);
	}

	/// Lays out again the quadrat of a filling cartouche at a given length.
	///
	/// The quadrat is first built again at its natural size (it may have been
	/// stretched by a previous layout). It is then stretched **along the lines
	/// only** (see [#stretchCartouche(MDCView, double, boolean)]): laying it out
	/// at a larger length would make the quadrat layout scale it down.
	private void fillCartouche(MDCView quadratView, double length) {
		double natural = quadratView.getNaturalLength();
		MDCView savedView = currentView;
		boolean savedCenterSigns = centerSigns;
		centerSigns = renderContext.jseshStyle().options().smallSignCentered();
		try {
			Cadrat cadrat = (Cadrat) quadratView.getModel();
			quadratView.replaceSubView(0, subViewBuilder.apply(cadrat.getHBox(0)));
			// The quadrat layout scales the view: it must start from scale 1.
			quadratView.reset();
			layout(quadratView);
		} finally {
			currentView = savedView;
			centerSigns = savedCenterSigns;
		}
		quadratView.setNaturalLength(natural);
		if (length > natural + FillLayout.EPSILON) {
			stretchCartouche(quadratView, length, currentTextOrientation.isHorizontal());
		}
	}

	/// Stretches a quadrat made of a cartouche, laid out at its natural size,
	/// to a given length along the lines (its width in lines, its height in
	/// columns). The other dimension, and the scale of the signs, are not
	/// changed.
	///
	/// The extra length goes through the quadrat, its box and the cartouche,
	/// each in the coordinates of its parent (each may be scaled), and the
	/// content of the cartouche is spread over it: the first item stays at the
	/// start, the last one goes to the end, and the others are evenly spaced. A
	/// lone item is centred.
	///
	/// @param quadratView the view of the quadrat.
	/// @param length its new length, in the coordinates of its parent.
	/// @param horizontal true for lines, false for columns.
	static void stretchCartouche(MDCView quadratView, double length, boolean horizontal) {
		double extra = length - lengthOf(quadratView, horizontal);
		if (extra <= 0) {
			return;
		}
		// quadrat, box, cartouche, and the content of the cartouche.
		MDCView view = quadratView;
		for (int depth = 0; depth < 4; depth++) {
			setLengthOf(view, lengthOf(view, horizontal) + extra, horizontal);
			// In the coordinates of the subviews.
			extra /= horizontal ? view.getXScale() : view.getYScale();
			if (depth < 3) {
				if (view.getNumberOfSubviews() == 0) {
					return;
				}
				view = view.getFirstSubView();
			}
		}
		// view is now the content of the cartouche.
		List<MDCView> items = new ArrayList<>();
		for (MDCView sub : view.getSubViews()) {
			if (lengthOf(sub, horizontal) > 0) {
				items.add(sub);
			}
		}
		for (int i = 0; i < items.size(); i++) {
			double shift = items.size() == 1 ? extra / 2 : extra * i / (items.size() - 1);
			if (horizontal) {
				items.get(i).getPosition().x += shift;
			} else {
				items.get(i).getPosition().y += shift;
			}
		}
	}

	private static double lengthOf(MDCView view, boolean horizontal) {
		return horizontal ? view.getWidth() : view.getHeight();
	}

	private static void setLengthOf(MDCView view, double length, boolean horizontal) {
		if (horizontal) {
			view.setWidth(length);
		} else {
			view.setHeight(length);
		}
	}

	/// The space between the frame of a zone and its content, frame included.
	public static double zoneFramePadding(JSeshStyle style) {
		return style.geometry().cartoucheMargin() + style.geometry().cartoucheLineWidth();
	}

	/// Method called just before specific layout visitor methods.
	///
	/// Use for code that should be called on all views. Note that this code is
	/// called *after* the subviews are built and laid out.
	void commonLayoutHook() {
		// The two directions differ in retrograde writing.
		currentView.setDirection(currentView.getModel().followsQuadratDirection() ? currentQuadratDirection()
				: currentTextDirection);
		currentView.setOrientation(currentTextOrientation);
	}

	/// The direction in which the content of the quadrats is laid out and drawn
	/// (see [jsesh.render.style.LayoutOptions#quadratDirection()]).
	private TextDirection currentQuadratDirection() {
		return renderContext.jseshStyle().options().quadratDirection();
	}

	/// Reset the internal state of the Layout before working on a new text chunk.
	///
	/// @param renderContext the current specifications for layout.
	public void reset(JSeshRenderContext renderContext, JSeshTechRenderContext techRenderContext) {
		this.renderContext = renderContext;
		this.techRenderContext = techRenderContext;
		this.hieroglyphsDrawer = new HieroglyphDrawer(renderContext.hieroglyphShapeRepository());
		JSeshStyle jseshStyle = renderContext.jseshStyle();
		currentTextOrientation = jseshStyle.options().textOrientation();
		currentTextDirection = jseshStyle.options().textDirection();
		centerSigns = jseshStyle.options().smallSignCentered();
	}

	/// Called when the complete model has been processed.
	public void cleanup() {
		renderContext = null;
	}

	private class LayoutAux extends ModelElementAdapter {
		@Override
		public void visitAbsoluteGroup(AbsoluteGroup g) {
			// Fix the position for all subviews.
			for (int i = 0; i < currentView.getNumberOfSubviews(); i++) {
				MDCView subv = currentView.getSubView(i);
				Hieroglyph h = g.getHieroglyphAt(i);
				subv.resetPos();
				double x, y;
				x = h.getX() * getGroupUnitScale();
				y = h.getY() * getGroupUnitScale();
				subv.getPosition().setLocation(x, y);
			}
			currentView.fitToSubViews(false);
			inAbsoluteGroup = false;
		}

		/// Lays out a character on its own. When the character is part of a
		/// run of text, its width is then adjusted by [TextRun#layoutRuns], and
		/// its position set by the layout of the parent view.
		@Override
		public void visitAlphabeticCharacter(AlphabeticCharacter c) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			String text = c.getDisplayString(jseshStyle.fonts().transliterationEncoding());
			Font f = jseshStyle.fonts().getFont(c.getScript());
			FontRenderContext fontRenderContext = techRenderContext.fontRenderContext();
			TextLayout layout = new TextLayout(text, f, fontRenderContext);
			currentView.setWidth(layout.getAdvance());
			// Use the font's ascent and descent, not the glyph's bounds, so that
			// all characters of a run share the same box and baseline.
			currentView.setHeight(layout.getAscent() + layout.getDescent());
			// Place the text baseline at alphabeticTextBaseline above the
			// quadrats' bottom line (which is at maxCadratHeight in the line).
			GeometrySpecification geometry = jseshStyle.geometry();
			currentView.setDeltaBaseY(
					geometry.maxCadratHeight() - geometry.alphabeticTextBaseline() - layout.getAscent());
		}

		/// Comments are not displayed.
		@Override
		public void visitComment(MdcComment c) {
			currentView.reset();
			currentView.resetPos();
		}

		/// Lays out the subviews of the current view, one after another, in
		/// the text orientation, keeping each run of text together, on a
		/// single line.
		///
		/// @param runs the runs of text among the subviews (not empty).
		/// @param horizontal true for horizontal text orientation.
		/// @param skip the space between two elements (not used inside runs).
		private void layoutWithRuns(List<TextRun> runs, boolean horizontal, double skip) {
			boolean mirrored = !currentView.getDirection().isLeftToRight();
			int n = currentView.getNumberOfSubviews();
			// First pass: extent of all units.
			double totalMain = 0; // total width (horizontal) or height (vertical)
			double maxCross = 0; // maximal height (horizontal) or width (vertical)
			int units = 0;
			int runIndex = 0;
			for (int i = 0; i < n;) {
				double main, cross;
				if (runIndex < runs.size() && runs.get(runIndex).start() == i) {
					TextRun run = runs.get(runIndex++);
					double h = 0;
					for (MDCView v : run.views(currentView)) {
						h = Math.max(h, v.getHeight());
					}
					main = horizontal ? run.width() : h;
					cross = horizontal ? h : run.width();
					i = run.end();
				} else {
					MDCView v = currentView.getSubView(i++);
					main = horizontal ? v.getWidth() : v.getHeight();
					cross = horizontal ? v.getHeight() : v.getWidth();
				}
				totalMain += main;
				maxCross = Math.max(maxCross, cross);
				units++;
			}
			totalMain += skip * (units - 1);
			if (horizontal) {
				currentView.setWidth(totalMain);
				currentView.setHeight(maxCross);
			} else {
				currentView.setWidth(maxCross);
				currentView.setHeight(totalMain);
			}
			// Second pass: positions.
			double pos = 0;
			runIndex = 0;
			for (int i = 0; i < n;) {
				if (runIndex < runs.size() && runs.get(runIndex).start() == i) {
					TextRun run = runs.get(runIndex++);
					List<MDCView> views = run.views(currentView);
					double lineHeight = 0;
					for (int k = 0; k < views.size(); k++) {
						MDCView v = views.get(k);
						v.resetPos();
						if (horizontal) {
							v.getPosition().setLocation(pos + run.layoutOffset(k, mirrored), 0);
						} else {
							double x0 = (maxCross - run.width()) / 2.0;
							v.getPosition().setLocation(x0 + run.layoutOffset(k, mirrored), pos);
						}
						lineHeight = Math.max(lineHeight, v.getHeight());
					}
					pos += (horizontal ? run.width() : lineHeight) + skip;
					i = run.end();
				} else {
					MDCView v = currentView.getSubView(i++);
					v.resetPos();
					if (horizontal) {
						v.getPosition().setLocation(pos, 0);
						pos += v.getWidth() + skip;
					} else {
						v.getPosition().setLocation((maxCross - v.getWidth()) / 2.0, pos);
						pos += v.getHeight() + skip;
					}
				}
			}
		}

		public void visitBasicItemList(BasicItemList l) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();

			List<TextRun> runs = TextRun.layoutRuns(currentView, jseshStyle.fonts(),
					techRenderContext.fontRenderContext());
			boolean horizontal = jseshStyle.options().textOrientation().equals(TextOrientation.HORIZONTAL);
			if (!runs.isEmpty()) {
				layoutWithRuns(runs, horizontal, jseshStyle.geometry().smallSkip());
			} else if (KerningPacker.hasKerning(currentView)) {
				layoutKernedList(horizontal);
			} else if (horizontal) {
				visitDefault(l);
			} else {
				currentView.stackTop(jseshStyle.geometry().smallSkip());
				currentView.centerSubViewHorizontally();
			}
		}

		/// Lays out a list of elements with kerning operators, one after another in the
		/// text orientation. The result is the same as without them, except for the kerning.
		private void layoutKernedList(boolean horizontal) {
			double cross = horizontal ? currentView.getMaximalHeightOfSubView()
					: currentView.getMaximalWidthOfSubView();
			for (MDCView sub : currentView.getSubViews()) {
				sub.resetPos();
				boolean kerning = KerningPacker.kerningOf(sub).isPresent();
				if (horizontal) {
					sub.getPosition().y = kerning ? (cross - sub.getHeight()) / 2 : 0;
				} else {
					sub.getPosition().x = (cross - sub.getWidth()) / 2;
				}
			}
			double length = packer(horizontal ? KerningAxis.HORIZONTAL : KerningAxis.VERTICAL).pack(currentView);
			currentView.setWidth(horizontal ? length : cross);
			currentView.setHeight(horizontal ? cross : length);
		}

		/// lay out a quadrat. This method is way too long.
		///
		/// This method is currently quite complex, as the ultimate quadrat shape
		/// depends on its environment.
		///
		/// besides, many parts have been added when they were needed.
		///
		/// TODO : re-interpret this method as a modular list of layout processes. (or
		/// something like that).
		///
		/// NOTE : It appears that "lone" elements on a line, on a cadrat, lone lines,
		/// etc... tend to deserve specific processing. We might consider this when we
		/// refactor the code.
		///
		/// @see jsesh.model.ModelElementVisitor#visitCadrat(jsesh.model.Cadrat)
		@Override
		public void visitCadrat(Cadrat c) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			new QuadratLayout(jseshStyle, hieroglyphsDrawer, kerner(), centerSigns, currentTextOrientation).layout(currentView,
					c);
			// A quadrat made of a cartouche which fills is a filling view, but,
			// unlike a running annotation, it has a real natural length: it pushes the
			// tab stops, and is then stretched to the width of the widest.
			if (fillingCartouche(c) != null) {
				currentView.setNaturalLength(
						currentTextOrientation.isHorizontal() ? currentView.getWidth() : currentView.getHeight());
			}
		}

		/// Lay out a cartouche. Lay out its internal parts, and also provide space for
		/// the cartouche frame.
		///
		/// Remember that a cartouche contains only one subview.
		@Override
		public void visitCartouche(Cartouche c) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();

			// layout the cartouche's internals :
			MDCView subView = currentView.getFirstSubView();

			// the dimension along the principal axis of the cartouche (width for
			// horizontal ones, height for vertical)
			double longDim = 0;
			// the other dimension.
			double smallDim = 2 * CartoucheSizeHelper.computeCartoucheSecondaryLength(jseshStyle, c.getType());

			/// cartouche inner part translation (reference and signs will be computed later)
			double dLong, dSmall;
			dSmall = CartoucheSizeHelper.computeCartoucheSecondaryLength(jseshStyle, c.getType());

			// The size of the squares of a hwt depends on the dimension across the text.
			double crossDim = currentTextOrientation.isHorizontal()
					? Math.max(subView.getHeight(), jseshStyle.geometry().maxCadratHeight()) + smallDim
					: Math.max(subView.getWidth() + smallDim, jseshStyle.geometry().maxCadratWidth() + smallDim);
			double squareSize = CartoucheSizeHelper.hwtSquareSize(jseshStyle, c.getHwtSquarePercent(), crossDim);

			longDim += CartoucheSizeHelper.computeCartouchePartLength(jseshStyle, c.getType(), c.getStartPart(),
					squareSize);

			dLong = longDim;

			longDim += CartoucheSizeHelper.computeCartouchePartLength(jseshStyle, c.getType(), c.getEndPart(),
					squareSize);

			if (currentTextOrientation.isHorizontal()) {
				currentView.setWidth(subView.getWidth() + longDim);
				currentView.setHeight(
						Math.max(subView.getHeight() + smallDim, jseshStyle.geometry().maxCadratHeight() + smallDim));
				// Position the cartouche's inner part :
				subView.getPosition().setLocation(dLong, dSmall);

			} else {
				currentView.setHeight(subView.getHeight() + longDim);
				// Maybe temporary :
				if (subView.getWidth() < jseshStyle.geometry().maxCadratWidth() + smallDim) {
					currentView.setWidth(jseshStyle.geometry().maxCadratWidth() + smallDim);
				} else {
					currentView.setWidth(subView.getWidth() + smallDim);
				}

				double innerMargin = (currentView.getWidth() - subView.getWidth()) / 2.0;

				// Position the cartouche's inner part :
				subView.getPosition().setLocation(innerMargin, dLong);

			}

			if (hasKernableEnds(c) && c.isKernLoops()) {
				kernCartoucheEnds(c, subView);
			}

			// Move the cartouche so that its inner part is
			// aligned
			// with
			// the main text.
			if (currentTextOrientation.isHorizontal()) {
				currentView.setDeltaBaseY(-dSmall);
				currentView.setDeltaBaseX(0);
			} else {
				currentView.setDeltaBaseY(0);
				currentView.setDeltaBaseX(-dSmall);
			}

			// Reset centering conditions (potentially changed in preLayoutHook)
			centerSigns = jseshStyle.options().smallSignCentered();

		}

		/// Can the content of this cartouche slip into its ends? Regular cartouches and circular
		/// enclosures have loops, and hwt enclosures may have a small square in a corner.
		private static boolean hasKernableEnds(Cartouche c) {
			return switch (c.getType()) {
				case CARTOUCHE, CIRCULAR_ENCLOSURE -> true;
				case HWT -> HwtSquareHelper.hasSquare(c.getStartPart()) || HwtSquareHelper.hasSquare(c.getEndPart());
				default -> false;
			};
		}

		/// The obstacle which an end of a cartouche is for the signs, if any.
		///
		/// @param part the part at this end.
		/// @param lowSide true for the end at the low end of the main axis.
		/// @param length the length of the cartouche, supposing the signs against this end.
		/// @return the obstacle (in layout coordinates), or null if this end doesn't let signs in.
		private Shape cartoucheEndObstacle(Cartouche c, CartouchePart part, boolean lowSide, boolean horizontal,
				double length, double cross) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			if (part == CartouchePart.NONE) {
				return null;
			}
			if (c.getType() == CartoucheType.HWT) {
				return HwtSquareHelper.hasSquare(part)
						? HwtSquareHelper.obstacle(jseshStyle, c.getHwtSquarePercent(), part, lowSide, horizontal, length, cross)
						: null;
			}
			CubicCurve2D loop = CartoucheLoopHelper.curve(jseshStyle, c.getType(), part, lowSide, horizontal, length, cross);
			return CartoucheLoopHelper.outside(loop, lowSide, horizontal);
		}

		/// Lets the content of a cartouche slip into its ends.
		///
		/// The ends of a regular cartouche or of a circular enclosure behave as if `%hkern`
		/// (`%vkern` in columns) was active between the content and the loop: a small sign in
		/// the middle of the line gets closer to the end than the chord of the loop, but never
		/// closer than the usual margin to the curve. The ends of a hwt enclosure with a square
		/// do the same: the square is an obstacle (considered as filled), and signs which stay
		/// clear of it slip into the corner, up to the end line. The cartouche gets shorter
		/// accordingly. The drawing does not change: it only depends on the size of the view.
		///
		/// The cartouche is supposed to be laid out as if the content was against the chords.
		/// Positions are in layout coordinates: the start of the cartouche is at the low end,
		/// also in right-to-left text.
		private void kernCartoucheEnds(Cartouche c, MDCView content) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			GeometrySpecification geometry = jseshStyle.geometry();
			boolean horizontal = currentTextOrientation.isHorizontal();
			KerningAxis axis = horizontal ? KerningAxis.HORIZONTAL : KerningAxis.VERTICAL;
			double cross = horizontal ? currentView.getHeight() : currentView.getWidth();
			// The same margin as between the cartouche body and its content.
			double skip = c.getType() == CartoucheType.HWT
					? geometry.cartoucheMargin() + geometry.cartoucheLineWidth()
					: geometry.cartoucheMargin() + geometry.cartoucheLineWidth() / 2.0;
			// An explicit space at the start or the end is room the user asked for. In a hwt, the
			// space of a stack such as `t:.` is only there to lift the sign: it does not count.
			Spaces spaces = c.getType() == CartoucheType.HWT ? Spaces.STANDALONE : Spaces.ALL;
			double squareSize = CartoucheSizeHelper.hwtSquareSize(jseshStyle, c.getHwtSquarePercent(), cross);
			double startLength = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle, c.getType(),
					c.getStartPart(), squareSize);
			double endLength = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle, c.getType(),
					c.getEndPart(), squareSize);
			double contentLength = horizontal ? content.getWidth() : content.getHeight();
			double contentStart = horizontal ? content.getPosition().x : content.getPosition().y;
			// How far the content moved towards the start.
			Shape startObstacle = cartoucheEndObstacle(c, c.getStartPart(), true, horizontal,
					contentStart + contentLength + endLength, cross);
			if (startObstacle != null) {
				double startShift = kerner(spaces).shiftTowardsShape(List.of(content), startObstacle, true, axis, skip,
						contentStart);
				contentStart -= startShift;
				if (horizontal) {
					content.getPosition().x = contentStart;
				} else {
					content.getPosition().y = contentStart;
				}
			}
			// The end is drawn against the end of the (moved) content.
			double length = contentStart + contentLength + endLength;
			Shape endObstacle = cartoucheEndObstacle(c, c.getEndPart(), false, horizontal, length, cross);
			if (endObstacle != null) {
				// The chords must not cross.
				double endShift = kerner(spaces).shiftTowardsShape(List.of(content), endObstacle, false, axis, skip,
						contentStart + contentLength - startLength);
				length -= endShift;
			}
			if (horizontal) {
				currentView.setWidth(length);
			} else {
				currentView.setHeight(length);
			}
		}

		@Override
		public void visitComplexLigature(ComplexLigature ligature) {
			List<Optional<LigatureZone>> zones = new ArrayList<>(3);

			// TODO attach ligature zones to final (rotated, scaled) shapes
			// TODO not to hieroglyphic codes !!!

			for (int i = 0; i < 3; i++) {
				double scale = computeScale();
				final double scale1; // we need a final var for map argument.
				if (ligature.getHieroglyph().getRelativeSize() != 100)
					scale1 = scale * ligature.getHieroglyph().getScaleFactor();
				else
					scale1 = scale;
				Optional<LigatureZone> ligatureZone = hieroglyphsDrawer
						.getLigatureZone(i, ligature.getHieroglyph().getCode())
						.map(z -> z.scale(scale1));
				zones.add(ligatureZone);
			}

			int index = 0;
			// The order of subviews will be view for : beforegroup,
			// hieroglyph, and aftergroup
			// beforegroup and aftergroup can influence the size and position of
			// the whole view (well, a simple fit will do)
			if (ligature.getBeforeGroup() != null) {
				MDCView beforeGroupView = currentView.getSubView(index);
				if (zones.get(0).isPresent()) {
					zones.get(0).ifPresent(z -> placeView(z, beforeGroupView));
				} else {
					// No zone : ^^^ operator has then the same value as "*".
				}
				// Update index for hieroglyph view
				index++;
			}
			// The hieroglyph is placed at 0,0, with scale 1.
			// (basically, we do nothing)
			index++;
			if (ligature.getAfterGroup() != null) {
				MDCView afterGroupView = currentView.getSubView(index);
				// If there is a "bottom" zone, we prefer it to the "after" zone.
				if (zones.get(2).isPresent()) {
					zones.get(2).ifPresent(z -> placeView(z, afterGroupView));
				} else if (zones.get(1).isPresent()) {
					zones.get(1).ifPresent(z -> placeView(z, afterGroupView));
				} else {
					// No zone : &&& operator has then the same value as "*".
				}
			}
			// Now, zone1 might for instance have negative coordinates. We correct
			// this :
			currentView.fitToSubViews(true);
		}

		/// Layout of an insertion: the inserted group is fitted into the free space of
		/// the main sign, according to the actual shapes of both.
		///
		/// The fit is computed in *drawing* coordinates, as the signs are drawn
		/// (this matters for right-to-left text, where views are mirrored). The sub
		/// views' positions are then converted to layout coordinates.
		@Override
		public void visitInsert(Insert insert) {
			// The sub views are in reading order, and the target may be either of them.			
			int targetIndex;
			int insertedIndex;
			// We use this rather dull code instead of a computation 
			// for readability sake.
			if (insert.getTarget() == Insert.TARGET_FIRST) {
				targetIndex = 0;
				insertedIndex = 1;
			} else {
				targetIndex = 1;
				insertedIndex = 0;
			}
			MDCView mainView = currentView.getSubView(targetIndex);
			MDCView insertedView = currentView.getSubView(insertedIndex);
			TextDirection direction = currentView.getDirection();
			boolean rightToLeft = TextDirection.RIGHT_TO_LEFT.equals(direction);

			ViewOutlineExtractor outlineExtractor = new ViewOutlineExtractor(hieroglyphsDrawer, computeScale(), direction);
			InsertPlacer.Result result = new InsertPlacer(outlineExtractor, rightToLeft).place(insert.getDirection(),
					insert.getDw(), insert.getDh(), mainView, insertedView);
			InsertionFitter.Placement placement = result.placement();
			Rectangle2D frame = result.frame();
			Rectangle2D mainBox = new Rectangle2D.Double(0, 0, mainView.getWidth(), mainView.getHeight());
			Rectangle2D insertedBox = new Rectangle2D.Double(0, 0, insertedView.getWidth(),
					insertedView.getHeight());

			insertedView.reScale(placement.scale());
			Rectangle2D placed = placement.transform().createTransformedShape(insertedBox).getBounds2D();
			// The whole group: the (possibly enlarged) frame and the inserted element.
			Rectangle2D whole = frame.createUnion(placed);
			double width = whole.getWidth();
			double height = whole.getHeight();
			currentView.setWidth(width);
			currentView.setHeight(height);

			double mainX = mainBox.getX() - whole.getMinX();
			double insertedX = placed.getMinX() - whole.getMinX();
			if (rightToLeft) {
				// Drawing mirrors layout positions across the view's width.
				mainX = width - mainX - mainView.getWidth();
				insertedX = width - insertedX - insertedView.getWidth();
			}
			mainView.getPosition().setLocation(mainX, mainBox.getY() - whole.getMinY());
			insertedView.getPosition().setLocation(insertedX, placed.getMinY() - whole.getMinY());
		}

		@Override
		public void visitDefault(ModelElement t) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			if (currentView.getNumberOfSubviews() != 0) {
				if (jseshStyle.options().textOrientation().equals(TextOrientation.HORIZONTAL)) {
					/* stick elements one after another */
					double width = currentView.getSumOfSubViewsWidths();
					width = width + jseshStyle.geometry().smallSkip() * (currentView.getNumberOfSubviews() - 1);
					currentView.setWidth(width);
					currentView.setHeight(currentView.getMaximalHeightOfSubView());
					currentView.distributeHorizontally();
				} else {
					/* vertical text orientation */
					/* stick elements one on top of the other */
					double height = currentView.getSumOfSubViewsHeights();
					height = height + jseshStyle.geometry().smallSkip() * (currentView.getNumberOfSubviews() - 1);
					currentView.setWidth(currentView.getMaximalWidthOfSubView());
					currentView.setHeight(height);
					currentView.distributeFromTopToBottom();
				}
			}
		}

		@Override
		public void visitHBox(HBox b) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();

			double h = currentView.getMaximalHeightOfSubView();

			// First, enlarge high signs which stand alone. The
			// idea, especially in vertical texts, is to deal with
			// cases like sw*(i*i:Z2)
			// in this example, we want the "sw" sign to be as high as
			// the whole cadrat.
			for (ViewIterator iter = currentView.iterator(); iter.hasNext();) {

				MDCView subView = iter.next();
				HorizontalListElement group = (HorizontalListElement) subView.getModel();
				// If the group is a lone hight sign, scale it to match the
				// height.

				// Something might also be done for subcadrats in a later
				// version.
				boolean shouldEnlarge = false;
				if (group.containsOnlyOneSign()) {
					if (subView.getHeight() > jseshStyle.geometry().largeSignSizeRatio()
							* hieroglyphsDrawer.getHeightOfA1()) {
						shouldEnlarge = true;
					}
				}

				if (shouldEnlarge) {
					// we limit scaling to the cases where the sign is not
					// explicitely scaled.
					Hieroglyph hiero = group.getLoneSign();
					if (hiero.getRelativeSize() == 100) {
						double scale = h / subView.getHeight();
						subView.reScale(scale);
					}
				}
				new ViewVerticalEnlarger().enlarge(subView, h);
			}

			// Compute the correct box dimensions
			double w = currentView.getSumOfSubViewsWidths();
			w += (currentView.getNumberOfSubviews() - 1) * jseshStyle.geometry().smallSkip();

			currentView.setHeight(h);
			currentView.setWidth(w);

			// The task of setting the positions of this view's subviews is dealt
			// with in the cadrat.
			for (ViewIterator iter = currentView.iterator(); iter.hasNext();) {
				MDCView subView = iter.next();
				new ViewVerticalEnlarger().enlarge(subView, h);
			}

			// With kerning, the horizontal positions are fixed here, as kerned elements
			// must stay together. Elements are aligned on the bottom line, as in the cadrat.
			if (b.containsKerning()) {
				for (MDCView subView : currentView.getSubViews()) {
					subView.getPosition().y = KerningPacker.kerningOf(subView).isPresent() ? h / 2
							: h - subView.getHeight();
				}
				currentView.setWidth(packer(KerningAxis.HORIZONTAL).pack(currentView));
			}
		}

		/// Kerning operators take no room: their place only depends on the elements around them.
		@Override
		public void visitKerning(Kerning kerning) {
			currentView.setWidth(0);
			currentView.setHeight(0);
		}

		@Override
		public void visitHieroglyph(Hieroglyph h) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();

			GeometrySpecification geometry = jseshStyle.geometry();
			// IMPORTANT : signs type should be a secure enum class.
			switch (h.getType()) {
				case SymbolCodes.SMALLTEXT: {
					// Temporary hack as proof of concept.
					String smallText = h.getSmallText();
					Dimension2D r = jseshStyle.smallTextDimensions(techRenderContext, smallText);
					currentView.setHeight(r.getHeight());
					currentView.setWidth(r.getWidth());
				}
					break;
				case SymbolCodes.FULLSHADE:
				case SymbolCodes.FULLSPACE:
					currentView.setWidth(geometry.maxCadratWidth());
					currentView.setHeight(geometry.maxCadratHeight());
					break;
				case SymbolCodes.QUATERSHADE:
				case SymbolCodes.HALFSPACE:
					currentView.setWidth(geometry.maxCadratWidth() / 2.0);
					currentView.setHeight(geometry.maxCadratHeight() / 2.0);
					break;
				case SymbolCodes.VERTICALSHADE:
					currentView.setWidth(geometry.maxCadratWidth() / 2.0);
					currentView.setHeight(geometry.maxCadratHeight());
					break;
				case SymbolCodes.HORIZONTALSHADE:
					currentView.setWidth(geometry.maxCadratWidth());
					currentView.setHeight(geometry.maxCadratHeight() / 2.0);
					break;
				case SymbolCodes.BEGINERASE:
				case SymbolCodes.ENDERASE:
				case SymbolCodes.REDPOINT:
				case SymbolCodes.BLACKPOINT:
				case SymbolCodes.BEGINEDITORADDITION:
				case SymbolCodes.ENDEDITORADDITION:
				case SymbolCodes.BEGINEDITORSUPERFLUOUS:
				case SymbolCodes.ENDEDITORSUPERFLUOUS:
				case SymbolCodes.BEGINPREVIOUSLYREADABLE:
				case SymbolCodes.ENDPREVIOUSLYREADABLE:
				case SymbolCodes.BEGINMINORADDITION:
				case SymbolCodes.ENDMINORADDITION:
				case SymbolCodes.BEGINSCRIBEADDITION:
				case SymbolCodes.ENDSCRIBEADDITION:
				case SymbolCodes.BEGINDUBIOUS:
				case SymbolCodes.ENDDUBIOUS: {
					// Two cases: either we have a base fixed shape (one quadrat
					// high-sign, typically)
					// or we will take our shape from the surrounding signs.
					// In the last case, we choose an arbitrary small size.

					boolean fixed = (h.getRelativeSize() != 100 || inAbsoluteGroup || h.isAloneInQuadrat()
							|| h.getAngle() != 0);

					if (!fixed) {
						currentView.setYStretchable(true);
					}

					Rectangle2D rect = hieroglyphsDrawer.getBBox(h.getCode(), h.getAngle(), fixed);
					currentView.setWidth(rect.getWidth());
					currentView.setHeight(rect.getHeight());
				}
					break;

				case SymbolCodes.MDCCODE: {

					String code = h.getCode();

					if (hieroglyphsDrawer.isKnown(code)) {
						int angle = h.getAngle();
						Rectangle2D s = hieroglyphsDrawer.getBBox(code, angle, true);

						// Take the font size into account.
						currentView.setHeight((s.getHeight() * computeScale()));
						currentView.setWidth((s.getWidth() * computeScale()));
					} else {
						Dimension2D r = jseshStyle.smallTextDimensions(techRenderContext, code);
						currentView.setHeight(r.getHeight());
						currentView.setWidth(r.getWidth());
					}
				}
					break;
			}
			if (h.getRelativeSize() != 100) {
				/*
				 * currentView.setWidth(currentView.getWidth() * h.getRelativeSize() / 100.0);
				 * currentView.setHeight(currentView.getHeight() * h.getRelativeSize() / 100.0);
				 */
				currentView.reScale(h.getRelativeSize() / 100.0);
			}

		}

		@Override
		public void visitHRule(HRule h) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			// NOTE : some views have a size which is a function of their
			// parent's size. For instance, some signs can fill an empty space
			// sizing should be better described (for instance, we could
			// use some "fill power" dimension, as is done in (La)TeX).
			GeometrySpecification geometry = jseshStyle.geometry();
			// At least one quadrat wide, and as wide as the page or the zone
			// if there is one. Without a width to fill, LineLayout widens the
			// rule to the width of the text once all the lines are known.
			double width = geometry.maxCadratWidth();
			if (currentTextOrientation.isHorizontal() && geometry.isWrapping()) {
				width = Math.max(width, geometry.maxLineWidth());
			}
			currentView.setWidth(width);
			currentView.setHeight(jseshStyle.geometry().wideLineWidth());
		}

		@Override
		public void visitLigature(Ligature l) {

			// Find the ligature
			List<String> codes = new ArrayList<>();
			for (int i = 0; i < l.getNumberOfChildren(); i++) {
				codes.add(l.getHieroglyphAt(i).getCode());
			}

			List<ExplicitPosition> pos = hieroglyphsDrawer.getPositions(codes);

			if (pos != null) {
				// Now, place the signs and compute the width :

				for (int k = 0; k < pos.size(); k++) {
					MDCView subv = currentView.getSubView(k);
					double x, y;
					// So, the ligature coordinates suppose unscaled signs.
					// We scale them...
					double signScale = computeScale();
					ExplicitPosition posAtk = pos.get(k);
					x = (posAtk.getX() * signScale * getGroupUnitScale());
					y = (posAtk.getY() * signScale * getGroupUnitScale());
					subv.resetPos();
					subv.reScale(posAtk.getScale() / 100.0);

					subv.getPosition().setLocation(x, y);

				}
			} else {
				// Use complex ligature if l has two elements :
				if (l.getNumberOfChildren() == 2) {
					// a) compute the larger element...
					// b) select which area to use
					// We consider first that the first element is larger, and that
					// we put the second "below" the sign.
					int largerSignIndex = 0; // Index of the "larger" sign
					int smallerSignIndex = 1; // Index of the "smaller" sign
					int ligatureZonePosition = 2; // position of ligature zone (0, 1 or 2)
					// If the second element is larger, use it and link *before*
					if (currentView.getSubView(1).getHeight() * 0.8 > currentView.getSubView(0).getHeight()) {
						largerSignIndex = 1;
						smallerSignIndex = 0;
						ligatureZonePosition = 0;
					}
					// In case the second ligature zone is missing from the first
					// element, try zone 1.
					if (ligatureZonePosition == 2 && !hieroglyphsDrawer
							.getLigatureZone(ligatureZonePosition, l.getHieroglyphAt(largerSignIndex).getCode())
							.isPresent()) {
						ligatureZonePosition = 1;
					}
					Optional<LigatureZone> ligatureZone = hieroglyphsDrawer
							.getLigatureZone(ligatureZonePosition, l.getHieroglyphAt(largerSignIndex).getCode());

					// Build the ligature.
					// Make it better ???
					if (ligatureZone.isPresent()) {
						LigatureZone z = ligatureZone.get();
						currentView.getSubView(largerSignIndex).resetPos();
						// Take into account the sign scale..
						z = z.scale(computeScale());
						// NEW code for the new complex ligature system.
						placeView(z, currentView.getSubView(smallerSignIndex));
						// End of new code.
					}
				} else if (l.getNumberOfChildren() == 3) {
					// We try a ligature centered around the 2nd sign.
					String code = l.getHieroglyphAt(1).getCode();
					Optional<LigatureZone> r1, r2;
					r1 = hieroglyphsDrawer.getLigatureZone(0, code);
					r2 = hieroglyphsDrawer.getLigatureZone(1, code);
					if (r1.isPresent() && r2.isPresent()) {
						LigatureZone z1 = r1.get().scale(computeScale());
						LigatureZone z2 = r2.get().scale(computeScale());
						currentView.getSubView(1).resetPos();
						placeView(z1, currentView.getSubView(0));
						placeView(z2, currentView.getSubView(2));
					}
				}
			}
			currentView.fitToSubViews(true);
		}

		@Override
		public void visitLineBreak(LineBreak b) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			// The actual layout is done in HieroglyphicText, because we need a global
			// view to decide LineBreak skips.
			currentView.setWidth(0.0);
			currentView.setHeight(jseshStyle.geometry().maxCadratHeight());
		}

		@Override
		public void visitModifier(Modifier mod) {
			super.visitModifier(mod);
		}

		@Override
		public void visitModifierList(ModifiersList l) {
			super.visitModifierList(l);
		}

		@Override
		public void visitOverwrite(Overwrite o) {
			double wmax, hmax;
			wmax = Math.max(currentView.getSubView(0).getWidth(), currentView.getSubView(1).getWidth());
			hmax = Math.max(currentView.getSubView(0).getHeight(), currentView.getSubView(1).getHeight());
			currentView.setWidth(wmax);
			currentView.setHeight(hmax);
			currentView.centerSubViewHorizontally();
			currentView.centerSubViewsVertically();
		}

		/// Layout of a stack: the two groups are drawn one over the other, centered
		/// (like [#visitOverwrite(Overwrite)] does for two signs).
		///
		/// Each group is first calibrated on its own, as a quadrat would be: if it is
		/// larger than the maximal quadrat height (maximal width in columns), it is
		/// scaled down, and the other group is left alone. Without it, the enclosing
		/// quadrat would scale the whole stack down, shrinking the group which already fits.
		@Override
		public void visitStack(Stack stack) {
			GeometrySpecification geometry = renderContext.jseshStyle().geometry();
			for (int i = 0; i < 2; i++) {
				MDCView subView = currentView.getSubView(i);
				double scale;
				if (currentTextOrientation.isHorizontal()) {
					scale = geometry.maxCadratHeight() / subView.getHeight();
				} else {
					scale = geometry.maxCadratWidth() / subView.getWidth();
				}
				if (scale < 1) {
					subView.reScale(scale);
				}
			}
			currentView.setWidth(currentView.getMaximalWidthOfSubView());
			currentView.setHeight(currentView.getMaximalHeightOfSubView());
			currentView.centerSubViewHorizontally();
			currentView.centerSubViewsVertically();
		}

		@Override
		public void visitPageBreak(PageBreak b) {
			// DO NOTHING HERE.
		}

		@Override
		public void visitPhilology(Philology p) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			// visitDefault(p.getBasicItemList());
			MDCView subView = currentView.getFirstSubView();

			double margin = PhilologyHelper.philologyWidth(p.getType()) + jseshStyle.geometry().smallSkip();

			currentView.getFirstSubView().getPosition().setLocation(margin, 0);
			currentView.setWidth(margin * 2 + subView.getWidth());
			currentView.setHeight(subView.getHeight());
		}

		@Override
		public void visitSubCadrat(SubCadrat c) {
			currentView.setWidth(currentView.getSumOfSubViewsWidths());
			currentView.setHeight(currentView.getMaximalHeightOfSubView());
			currentView.distributeHorizontally();
		}

		@Override
		public void visitSuperScript(Superscript s) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			// Dimension2D dims = jseshStyle.getSuperScriptDimensions(s.getText());
			Dimension2D dims = jseshStyle.smallTextDimensions(techRenderContext, s.getText());
			currentView.setWidth(dims.getWidth());
			currentView.setHeight(Math.max(jseshStyle.geometry().maxCadratHeight(),
					dims.getHeight() + jseshStyle.geometry().smallSkip() * 2));
		}

		@Override
		public void visitAbsoluteTab(AbsoluteTab t) {
			// Empty method. Tab stops are handled when laying out the HieroglyphicText.
		}

		@Override
		public void visitTab(Tab t) {
			// Empty method: tabs are handled when laying out the top items.
		}

		/// A running annotation is a line along the text: `percent` % of a
		/// quadrat long, and one quadrat across. With `size=fill` its natural
		/// length is 0, and it is stretched by [FillLayout] (to the rest of its
		/// line, or of its tab cell).
		@Override
		public void visitRunningAnnotation(RunningAnnotation a) {
			GeometrySpecification geometry = renderContext.jseshStyle().geometry();
			double length = a.isFill() ? 0.0 : a.getPercent() * zoneLengthUnit(renderContext.jseshStyle());
			if (currentTextOrientation.isHorizontal()) {
				currentView.setWidth(length);
				currentView.setHeight(geometry.maxCadratHeight());
			} else {
				currentView.setWidth(geometry.maxCadratWidth());
				currentView.setHeight(length);
			}
			if (a.isFill()) {
				currentView.setNaturalLength(0.0);
			}
		}

		/// Layout the top item list.
		///
		/// @param t the list of items to lay out.
		@Override
		public void visitHieroglyphicText(HieroglyphicText t) {
			// monoliticVisitHieroglyphicText(t);
			layoutTopItems();
		}

		/// The content of a zone is laid out as a text, in the zone's context
		/// (see [Layout#preLayoutHook(MDCView)]). The content of a free zone
		/// is laid out by [#layoutFreeItems(ZoneContent)].
		@Override
		public void visitZoneContent(ZoneContent content) {
			if (content.isFree()) {
				layoutFreeItems(content);
			} else {
				layoutTopItems();
			}
		}

		/// Places the items of a free zone (zones and pictures) at their own
		/// position, `x` and `y`, in percent of a quadrat. The content is as
		/// large as the bounding box of the items, from the origin. The
		/// position of a turned zone is the one of the box around it.
		///
		/// As everywhere, the layout places the items from the left; in a
		/// right-to-left free zone, the drawing mirrors them, so that `x` is
		/// the distance from the right edge.
		private void layoutFreeItems(ZoneContent content) {
			double unit = zoneLengthUnit(renderContext.jseshStyle());
			double width = 0;
			double height = 0;
			for (int i = 0; i < currentView.getNumberOfSubviews(); i++) {
				MDCView v = currentView.getSubView(i);
				TopItem item = content.getItemAt(i);
				double x = 0;
				double y = 0;
				if (item instanceof Zone z) {
					x = z.getParameters().xOrZero() * unit;
					y = z.getParameters().yOrZero() * unit;
				} else if (item instanceof Picture picture) {
					x = picture.getParameters().xOrZero() * unit;
					y = picture.getParameters().yOrZero() * unit;
				}
				v.resetPos();
				v.getPosition().setLocation(x, y);
				// A turned zone occupies the box around it (see visitZone).
				width = Math.max(width, x + v.getOuterWidth());
				height = Math.max(height, y + v.getOuterHeight());
			}
			currentView.setWidth(width);
			currentView.setHeight(height);
		}

		/// A picture has the size given by its parameters (see
		/// [PictureParameters#size]), or its own size (one SVG unit is one
		/// point). A picture which can't be found is one quadrat wide and high,
		/// unless its parameters give a size.
		@Override
		public void visitPicture(Picture picture) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			double quadrat = jseshStyle.geometry().maxCadratHeight();
			double naturalWidth = quadrat;
			double naturalHeight = quadrat;
			Optional<SvgPicture> svg = renderContext.pictureSource().get(picture.getRef());
			if (svg.isPresent()) {
				naturalWidth = svg.get().getWidth();
				naturalHeight = svg.get().getHeight();
			}
			double[] size = picture.getParameters().size(naturalWidth, naturalHeight, 1.0,
					zoneLengthUnit(jseshStyle));
			currentView.setWidth(size[0]);
			currentView.setHeight(size[1]);
		}

		/// A zone is its content, of natural or fixed size, plus the frame's
		/// padding. It is aligned so that its content starts where the
		/// quadrats of the line (or column) start, then moved across the line
		/// by its `shift` (see [ZoneParameters#shift()]).
		///
		/// The content is laid out at full size, in the zone's own quadrats; a
		/// zone with a `scale` then scales its view (signs, gaps, lines and all).
		///
		/// A zone of a free zone may be turned (see [ZoneParameters#rotation()]):
		/// its view keeps its own size, and is turned in its parent (see
		/// [MDCView#setRotation(double)]).
		@Override
		public void visitZone(Zone zone) {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			ZoneParameters p = zone.getParameters();
			MDCView content = currentView.getFirstSubView();
			double unit = zoneLengthUnit(jseshStyle);
			double padding = p.frame() ? zoneFramePadding(jseshStyle) : 0.0;
			double width = p.width() != ZoneParameters.UNSET ? p.width() * unit : content.getWidth();
			double height = p.height() != ZoneParameters.UNSET ? p.height() * unit : content.getHeight();
			boolean horizontalParent = currentTextOrientation.isHorizontal();
			Double forced = forcedLengths.get(zone);
			if (forced != null) {
				// Stretched by its parent, to fill its line.
				double inner = forcedInnerLength(p, forced, jseshStyle);
				if (horizontalParent) {
					width = inner;
				} else {
					height = inner;
				}
			}
			if (zone.getContent().getNumberOfChildren() == 0) {
				// An empty zone stays visible, and can be clicked into.
				width = Math.max(width, jseshStyle.geometry().maxCadratHeight());
				height = Math.max(height, jseshStyle.geometry().maxCadratHeight());
			}
			// The content takes the whole inner area, so that right-to-left
			// content is mirrored across the zone's width, not its own.
			content.setWidth(width);
			content.setHeight(height);
			if (p.scale() != ZoneParameters.UNSET) {
				content.reScale(p.scaleFactor());
				width = content.getWidth();
				height = content.getHeight();
			}
			content.resetPos();
			content.getPosition().setLocation(padding, padding);
			currentView.setWidth(width + 2 * padding);
			currentView.setHeight(height + 2 * padding);
			if (!p.fills(horizontalParent)) {
				currentView.setNaturalLength(Double.NaN);
			} else if (forced == null) {
				currentView.setNaturalLength(horizontalParent ? currentView.getWidth() : currentView.getHeight());
			}
			// In a free zone, the zone is placed by its x and y only, and may
			// be turned (around its centre, frame included).
			boolean inFreeZone = ZoneContent.isInFreeZone(zone);
			currentView.setRotation(inFreeZone ? p.rotation() : 0);
			double shift = inFreeZone ? 0 : p.shift() * unit;
			if (currentTextOrientation.isHorizontal()) {
				currentView.setDeltaBaseX(0);
				currentView.setDeltaBaseY(shift - padding);
			} else {
				currentView.setDeltaBaseX(shift - padding);
				currentView.setDeltaBaseY(0);
			}
		}

		/// A margin note is its content, scaled. Its place outside the line is
		/// given by the layout of its parent (see [MarginNotePlacer]).
		@Override
		public void visitMarginNote(MarginNote marginNote) {
			MDCView content = currentView.getFirstSubView();
			double width = content.getWidth();
			double height = content.getHeight();
			if (marginNote.getContent().getNumberOfChildren() == 0) {
				// An empty margin note can be clicked into.
				width = Math.max(width, renderContext.jseshStyle().geometry().maxCadratHeight());
				height = Math.max(height, renderContext.jseshStyle().geometry().maxCadratHeight());
			}
			content.setWidth(width);
			content.setHeight(height);
			content.reScale(marginNote.getParameters().scaleFactor());
			content.resetPos();
			currentView.setWidth(content.getWidth());
			currentView.setHeight(content.getHeight());
			currentView.setDeltaBaseX(0);
			currentView.setDeltaBaseY(0);
		}

		/// Lays out the top items of a text or of a zone (the subviews of the
		/// current view) in lines or columns, with a [TopItemLayout] strategy.
		public void layoutTopItems() {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			// currentView contains the content for all pages.
			// we need
			// a) to extract the individual page content
			// b) to layout this content as individual lines
			// c) to dispatch these lines in individual pages, and layout them
			// again.
			// (althought it might be interesting to retrieve the work done in b,
			// but this requires a notion of "line".
			// LineLayout topItemLayout= null;
			TopItemLayout topItemLayout = null;

			// using a factory at this point would be overkill.
			if (currentTextOrientation.equals(TextOrientation.HORIZONTAL)) {
				topItemLayout = new LineLayout(currentView, jseshStyle, kerner());
			} else {
				topItemLayout = new ColumnLayout(currentView, jseshStyle, kerner());
			}

			List<TextRun> runs = TextRun.layoutRuns(currentView, jseshStyle.fonts(),
					techRenderContext.fontRenderContext());
			if (currentView.getModel() instanceof ZoneContent content
					&& content.getParent() instanceof TextBlock block && !savedZoneStates.isEmpty()) {
				topItemLayout.enableTabs(tabGap(block.getParameters(), savedZoneStates.peek().renderContext().jseshStyle(),
						jseshStyle));
			}
			// Lines are not stretched when their alignment is ignored; columns
			// always keep their alignment.
			topItemLayout.enableFill(Layout.this::fillZone,
					!currentTextOrientation.isHorizontal() || !jseshStyle.options().ignoreLineAlignment());
			int runIndex = 0;
			topItemLayout.startLayout();
			// Ok. Currently, even for long texts, the
			// layout time is very short
			// between 71 and 21ms for Horus and Seth, which is a really long text
			// (by ancient egyptian standards)
			// on a eeepc, which is not specially the fastest computer in the world.
			// So we don't bother for efficiency too much at that time.
			int i = 0;
			while (i < currentView.getNumberOfSubviews()) {
				if (runIndex < runs.size() && runs.get(runIndex).start() == i) {
					// A run of text is placed as a block.
					TextRun run = runs.get(runIndex++);
					List<MDCView> views = run.views(currentView);
					for (MDCView v : views) {
						v.resetPos();
					}
					topItemLayout.layoutTextRun(run, views);
					i = run.end();
				} else {
					MDCView v = currentView.getSubView(i++);
					v.resetPos();
					topItemLayout.layoutElement(v);
				}
				// TODO : add here something to change the current layout if needed.
			}
			topItemLayout.endLayout();
			currentView.setWidth(topItemLayout.getDocumentArea().getWidth());
			currentView.setHeight(topItemLayout.getDocumentArea().getHeight());
			currentView.setSeparators(topItemLayout.getSeparatorPositions());
		}

		/// The minimal space between a tab cell and the next tab stop, in a
		/// zone: its `tabgap`, or else the space between signs.
		///
		/// @param p the settings of the zone.
		/// @param parentStyle the style of the enclosing zone or text (which
		///        gives the unit of the zone's lengths, see [#zoneRenderContext]).
		/// @param zoneStyle the style of the content of the zone.
		private double tabGap(ZoneParameters p, JSeshStyle parentStyle, JSeshStyle zoneStyle) {
			if (p.tabGap() != ZoneParameters.UNSET) {
				return p.tabGap() * zoneLengthUnit(parentStyle);
			}
			return zoneStyle.geometry().smallSkip();
		}

		private Kerner kerner() {
			return kerner(Spaces.IGNORED);
		}

		/// @param spaces how spaces count as obstacles (see [Kerner]).
		private Kerner kerner(Spaces spaces) {
			return new Kerner(hieroglyphsDrawer, computeScale(), currentQuadratDirection(), spaces);
		}

		/// @param axis the axis of the kerning.
		/// @return a packer which leaves the space between signs between the
		///         elements which are not kerned.
		private KerningPacker packer(KerningAxis axis) {
			return new KerningPacker(kerner(), axis, renderContext.jseshStyle().geometry().smallSkip());
		}

		// Weird code, which supposes that the reference font has a scale of 18.0 for A1
		// It could be moved to geometry specifications, and the scaling removed.
		private double getGroupUnitScale() {
			return hieroglyphsDrawer.getGroupUnitLength()
					* computeScale();
		}

		/// Compute the scale from the "font" space to the current drawing space.
		private double computeScale() {
			JSeshStyle jseshStyle = renderContext.jseshStyle();
			return hieroglyphsDrawer.scaleFromFontToStyle(jseshStyle);
		}

		/// Auxiliary expert, able to enlarge view vertically. This is used in an hbox,
		/// to set subcadrats to the hbox's height.
		class ViewVerticalEnlarger extends ModelElementAdapter {

			double height;

			MDCView view;

			public void enlarge(MDCView subView, double h) {
				height = h;
				view = subView;
				subView.getModel().accept(this);
			}

			@Override
			public void visitSubCadrat(SubCadrat c) {
				MDCView basicElementsListView = view.getFirstSubView();
				boolean changed = false;
				for (int i = 0; i < basicElementsListView.getNumberOfSubviews(); i++) {
					MDCView elementView = basicElementsListView.getSubView(i);
					if (elementView.isYStretchable()) {
						elementView.setHeight(height);
						elementView.distributeFromTopToBottom();
						changed = true;
					}
				}
				if (changed) {
					basicElementsListView.fitToSubViews(false);
					view.fitToSubViews(false);
				}

			}

			@Override
			public void visitHieroglyph(Hieroglyph h) {
				if (view.isYStretchable()) {
					view.setHeight(height);
				}
			}
		}
	}

	/// Place a subview in a ligature zone. The subview is scaled to fit the zone,
	/// then positioned according to the zone's gravity.
	///
	/// @param z       the zone.
	/// @param subView the view to place.
	private void placeView(LigatureZone z, MDCView subView) {
		// z.placeView(subview);
		subView.scaleToFitDimensions(z.getWidth(), z.getHeight());
		double xpos = 0;
		double ypos = 0;

		if (HorizontalGravity.START.equals(z.getHorizontalGravity())) {
			xpos = z.getMinX();
		} else if (HorizontalGravity.END.equals(z.getHorizontalGravity())) {
			xpos = z.getMinX() + z.getWidth() - subView.getWidth();
		} else {
			xpos = z.getMinX() + (z.getWidth() - subView.getWidth()) / 2.0;
		}

		if (VerticalGravity.TOP.equals(z.getVerticalGravity())) {
			ypos = z.getMinY();
		} else if (VerticalGravity.BOTTOM.equals(z.getVerticalGravity())) {
			ypos = z.getMinY() + z.getHeight() - subView.getHeight();
		} else {
			ypos = z.getMinY() + (z.getHeight() - subView.getHeight()) / 2.0;
		}
		subView.getPosition().setLocation(xpos, ypos);
	}
}
