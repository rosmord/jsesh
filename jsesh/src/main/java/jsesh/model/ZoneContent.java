/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

import java.util.ArrayList;
import java.util.List;

/// The content of a [Zone]: a text of its own, laid out in lines or columns.
///
/// Like [HieroglyphicText], it accepts every [TopItem]: line breaks, tabs,
/// and other zones. A page break in a zone is laid out as a line break.
///
/// The content of a *free zone* (see [ZoneParameters#free()]) only holds
/// zones and pictures, each placed at its own position.
public class ZoneContent extends EmbeddedModelElement implements ItemSequence {

    private static final long serialVersionUID = 4120795367524061347L;

    public ZoneContent() {
    }

    public ZoneContent(List<? extends TopItem> items) {
        insertItemsAt(0, items);
    }

    @Override
    public TopItem getItemAt(int index) {
        return (TopItem) getChildAt(index);
    }

    /// Is this the content of a free zone (`%zone[layout=free]`)?
    public boolean isFree() {
        return getParent() instanceof Zone z && z.getParameters().free();
    }

    /// Is an item placed directly in a free zone, where it has a position?
    ///
    /// @param item a top item.
    /// @return true if its parent is the content of a free zone.
    public static boolean isInFreeZone(TopItem item) {
        return item.getParent() instanceof ZoneContent c && c.isFree();
    }

    /// A zone accepts all top items; a free zone only accepts zones and
    /// pictures.
    @Override
    public boolean accepts(TopItem item) {
        return item != null && (!isFree() || acceptedInFreeZone(item));
    }

    /// Can an item be placed directly in a free zone?
    ///
    /// @param item a top item.
    /// @return true for zones and pictures.
    public static boolean acceptedInFreeZone(TopItem item) {
        return item instanceof Zone || item instanceof Picture;
    }

    /// The items to put in a free zone: zones and pictures are kept as they
    /// are, and each run of other items is wrapped in a zone at (0, 0).
    ///
    /// @param items the items (not changed; they are reused, not copied).
    /// @return the items for the free zone.
    public static List<TopItem> wrapForFreeZone(List<? extends TopItem> items) {
        List<TopItem> result = new ArrayList<>();
        List<TopItem> run = new ArrayList<>();
        for (TopItem item : items) {
            if (acceptedInFreeZone(item)) {
                if (!run.isEmpty()) {
                    result.add(new Zone(ZoneParameters.DEFAULT, new ZoneContent(run)));
                    run = new ArrayList<>();
                }
                result.add(item);
            } else {
                run.add(item);
            }
        }
        if (!run.isEmpty()) {
            result.add(new Zone(ZoneParameters.DEFAULT, new ZoneContent(run)));
        }
        return result;
    }

    /// The items of a free zone are placed at their own position: their order
    /// is not their place.
    @Override
    public boolean placesChildrenFreely() {
        return isFree();
    }

    @Override
    public void insertItemsAt(int index, List<? extends TopItem> items) {
        if (!acceptsAll(items)) {
            throw new IllegalArgumentException(
                    "Can't insert null items in a zone, nor other items than zones and pictures in a free zone");
        }
        addChildrenAt(index, items);
    }

    @Override
    public List<TopItem> removeItems(int start, int end) {
        List<TopItem> result = new ArrayList<>();
        for (EmbeddedModelElement e : removeChildren(start, end)) {
            result.add((TopItem) e);
        }
        return result;
    }

    @Override
    public void accept(ModelElementVisitor v) {
        v.visitZoneContent(this);
    }

    @Override
    public String toString() {
        return getChildrenAsString();
    }

    @Override
    public int compareToAux(ModelElement e) {
        return compareContents(e);
    }

    @Override
    public ZoneContent deepCopy() {
        ZoneContent r = new ZoneContent();
        copyContentTo(r);
        return r;
    }

    /// A zone can't be part of a quadrat.
    @Override
    public HorizontalListElement buildHorizontalListElement() {
        return null;
    }

    @Override
    public TopItem buildTopItem() {
        return new Zone(ZoneParameters.DEFAULT, deepCopy());
    }

    @Override
    public boolean isNavigable() {
        return true;
    }

    @Override
    public boolean edgeGapsAreStops() {
        return true;
    }

    /// It structures the line, and keeps the direction of the text.
    @Override
    public boolean followsQuadratDirection() {
        return false;
    }
}
