package jsesh.model;

import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;


/**
 * <p>
 *
 * @author Rosmorduc
 * </p>
 */
public class Cartouche extends InnerGroup {

    /**
     *
     */
    private static final long serialVersionUID = 4695009410080992441L;

    /**
     * <p>
     * see endPart
     * </p>
     *
     */
    private CartouchePart startPart;

    /**
     * <p>
     * indicates how the last extremity of the cartouche should be drawn. See
     * {@link CartouchePart} for the meaning of each value.
     * </p>
     *
     */
    private CartouchePart endPart;

    /**
     * <p>
     * the kind of cartouche, serekh, hwt-sign, castle or circular enclosure.
     * </p>
     *
     */
    private CartoucheType type;

    /**
     * Whether the cartouche should be stretched to fill its tab cell (or the
     * free space of its line). {@code <-ra->[fill]} in MdC.
     */
    private boolean fill;

    /**
     * Whether the signs may slip into the loops of the cartouche
     * ({@code <-ra->[kern=no]} in MdC turns it off). On by default.
     */
    private boolean kernLoops = true;

    /// The size of the small squares of a hwt enclosure, as a percentage of the
    /// dimension across the text; 0 means the size given by the style.
    private int hwtSquarePercent = 0;

    /**
     * <p>
     * Creates a cartouche.
     * </p>
     * <p>
     *
     * @param type which actual kind of cartouche should be drawn
     * </p>
     * <p>
     * @param startPart describe which part of the cartouche to draw first.
     * </p>
     * <p>
     * @param endPart describe the last part of the cartouche to draw.
     * </p>
     * <p>
     * @param content the content of the cartouche
     * </p>
     */
    public Cartouche(CartoucheType type, CartouchePart startPart, CartouchePart endPart, BasicItemList content) {
        this(type, startPart, endPart, content, false);
    }

    /// Creates a cartouche which may be stretched (see [#isFill()]).
    public Cartouche(CartoucheType type, CartouchePart startPart, CartouchePart endPart, BasicItemList content,
            boolean fill) {
        this.fill = fill;
        this.type = type;
        this.startPart = startPart;
        this.endPart = endPart;
        //setChildAt(0, content);
        addChildAt(0, content);
    } // end Cartouche

    /**
     * <p>
     * indicates how the first extremity of the cartouche should be drawn.
     * See {@link CartouchePart} for the meaning of each value.
     * </p>
     *
     * @return the start part code.
     *
     */
    public CartouchePart getStartPart() {
        return startPart;
    }

    public void setStartPart(CartouchePart _startPart) {
        startPart = _startPart;
    }

    /**
     * <p>
     * indicates how the last extremity of the cartouche should be drawn.
     * See {@link CartouchePart} for the meaning of each value.
     * </p>
     *
     * @return the end part code.
     *
     */
    public CartouchePart getEndPart() {
        return endPart;
    }

    public void setEndPart(CartouchePart _endPart) {
        endPart = _endPart;
    }

    /**
     * Returns the type of the cartouche.
     *
     * @return the type of the cartouche.
     */
    public CartoucheType getType() {
        return type;
    }

    public void setType(CartoucheType _type) {
        type = _type;
    }

    /// Whether this cartouche is stretched to the width of its tab cell (or to
    /// the free space of its line), its content being justified.
    ///
    /// The natural width of the cartouche still counts when tab stops are
    /// computed: all the cartouches of a tab column end up as wide as the widest.
    public boolean isFill() {
        return fill;
    }

    public void setFill(boolean fill) {
        this.fill = fill;
    }

    /// Whether the content may slip into the bulge of the loops at the ends of
    /// the cartouche, as if there was a kerning between the loop and the content.
    /// On by default; `<-ra->[kern=no]` in MdC turns it off. It concerns
    /// regular cartouches and circular enclosures (the loops), and hwt enclosures (the
    /// small square of an end, considered as filled).
    public boolean isKernLoops() {
        return kernLoops;
    }

    public void setKernLoops(boolean kernLoops) {
        this.kernLoops = kernLoops;
    }

    /// The size of the small squares of a hwt enclosure, as a percentage of the
    /// dimension across the text (the height in a line, the width in a column).
    /// `<h2-i-h3>[square=30]` in MdC.
    ///
    /// @return the percentage (1 to 100), or 0 for the default size, given by the style.
    public int getHwtSquarePercent() {
        return hwtSquarePercent;
    }

    /// @param hwtSquarePercent the percentage; values outside 1..100 mean the default size (0).
    public void setHwtSquarePercent(int hwtSquarePercent) {
        this.hwtSquarePercent = hwtSquarePercent >= 1 && hwtSquarePercent <= 100 ? hwtSquarePercent : 0;
    }

    /*
	 * @see jsesh.model.ModelElement#Accept(jsesh.model.ModelElementVisitor)
     */
    public void accept(ModelElementVisitor v) {
        v.visitCartouche(this);
    }

    /*
	 * (non-Javadoc)
	 *
	 * @see java.lang.Object#toString()
     */
    public String toString() {
        return "(cartouche " + getChildrenAsString() + ")";
    }

    /**
     * returns the list of items contained in this cartouche.
     *
     * @return the list of items contained in this cartouche.
     */
    public BasicItemList getBasicItemList() {
        return (BasicItemList) getChildAt(0);
    }

    /*
	 * (non-Javadoc)
	 *
	 * @see jsesh.model.ModelElement#compareToAux(jsesh.model.ModelElement)
     */
    public int compareToAux(ModelElement e) {
        int result = compareContents(e);
        if (result == 0) {
            Cartouche c = (Cartouche) e;
            ;
            result = Character.compare(type.code(), c.type.code());
            if (result == 0) {
                result = Integer.compare(startPart.digit(), c.startPart.digit());
                if (result == 0) {
                    result = Integer.compare(endPart.digit(), c.endPart.digit());
                    if (result == 0) {
                        result = Boolean.compare(fill, c.fill);
                        if (result == 0) {
                            result = Boolean.compare(kernLoops, c.kernLoops);
                            if (result == 0) {
                                result = Integer.compare(hwtSquarePercent, c.hwtSquarePercent);
                            }
                        }
                    }
// As cartouches are no more top-level items, they don't have state anymore
//					if (result == 0) {
//						result = getState().compareTo(c.getState());
//					}
                }
            }
        }
        return result;
    }

    /* (non-Javadoc)
	 * @see jsesh.model.ModelElement#deepCopy()
     */
    public Cartouche deepCopy() {
        BasicItemList l = (BasicItemList) getBasicItemList().deepCopy();
        Cartouche c = new Cartouche(type, startPart, endPart, l, fill);
        c.kernLoops = kernLoops;
        c.hwtSquarePercent = hwtSquarePercent;
        // As cartouches are no more top-level items, they don't have state anymore
        //copyStateTo(c);
        return c;
    }

    /**
     * A cartouche is never considered as containing only one sign, as it's a
     * sign in itself.
     *
     * @return always false.
     */
    @Override
    public boolean containsOnlyOneSign() {
        return false;
    }

    @Override
    protected boolean equalsIgnoreIdAux(ModelElement other) {
        Cartouche c = (Cartouche) other;
        return (
                this.type == c.type
                && this.startPart == c.startPart
                && this.endPart == c.endPart
                && this.fill == c.fill
                && this.kernLoops == c.kernLoops
                );
    }

    @Override
    public boolean isNavigable() {
        return true;
    }
} // end Cartouche
