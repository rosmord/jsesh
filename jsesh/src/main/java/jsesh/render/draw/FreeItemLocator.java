/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.draw;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jsesh.model.HieroglyphicText;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.Picture;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.model.constants.TextDirection;
import jsesh.render.view.MDCView;

/// Finds the item of a free zone (a zone or a picture placed at its own
/// position) under a point, to move it with the mouse.
///
/// The item found is the one drawn on top: in a free zone, the zones are
/// drawn after the pictures, and later items after earlier ones (see
/// [ViewDrawer]). When a zone of a free zone contains another free zone, an
/// item of the inner one, under the point, is preferred.
///
/// Points are in the *root* system of the view of the text (the one given to
/// [ViewDrawer], before the scale of the editor).
public final class FreeItemLocator {

    /// An item of a free zone, under a point.
    ///
    /// @param position     the position of the item in the text: the path of
    ///                     child indices leading to it.
    /// @param picture      is it a picture (else, a zone)?
    /// @param outline      the area of the item, in the root system.
    /// @param parentToRoot from the local system of the content of its free
    ///                     zone to the root system.
    /// @param rightToLeft  is the free zone right-to-left (its `x` is then
    ///                     measured from its right edge)?
    public record FreeItem(MDCPosition position, boolean picture, Shape outline, AffineTransform parentToRoot,
            boolean rightToLeft) {

        /// A move of the mouse, in the layout system of the free zone: the
        /// change of the `x` and `y` of the item (before the conversion to
        /// percents of a quadrat). The scale of the enclosing zones and the
        /// direction of the free zone are taken into account.
        ///
        /// @param rootFrom the start of the move, in the root system.
        /// @param rootTo   its end, in the root system.
        /// @return the change of x and y.
        public Point2D layoutDelta(Point2D rootFrom, Point2D rootTo) {
            try {
                Point2D from = parentToRoot.inverseTransform(rootFrom, null);
                Point2D to = parentToRoot.inverseTransform(rootTo, null);
                double dx = to.getX() - from.getX();
                return new Point2D.Double(rightToLeft ? -dx : dx, to.getY() - from.getY());
            } catch (NoninvertibleTransformException e) {
                return new Point2D.Double(0, 0);
            }
        }
    }

    private final PlacedView root;

    /// @param rootView the view of the whole text.
    public FreeItemLocator(MDCView rootView) {
        this.root = PlacedView.root(rootView);
    }

    /// @param root the view of the whole text, placed.
    FreeItemLocator(PlacedView root) {
        this.root = root;
    }

    /// See [TextGeometry#pictureAt(Point2D)].
    Optional<MDCPosition> pictureAt(Point2D rootPoint) {
        return searchPicture(root, rootPoint);
    }

    /// Pictures stand in texts and zones, possibly nested: we follow the item
    /// drawn on top under the point.
    private Optional<MDCPosition> searchPicture(PlacedView container, Point2D rootPoint) {
        boolean free = container.model() instanceof ZoneContent content && content.isFree();
        for (int i : topFirst(container, free)) {
            Optional<PlacedView> child = container.child(i)
                    .filter(c -> c.toLocal(rootPoint).filter(c::containsLocal).isPresent());
            if (child.isEmpty()) {
                continue;
            }
            PlacedView c = child.get();
            if (c.model() instanceof Picture) {
                return Optional.of(MDCPosition.of(c.path()));
            }
            return canHoldFreeZones(c.model()) ? searchPicture(c, rootPoint) : Optional.empty();
        }
        return Optional.empty();
    }

    /// The item of a free zone drawn on top at a point.
    ///
    /// @param rootPoint a point, in the root system.
    /// @return the item, or empty if there is none there.
    public Optional<FreeItem> itemAt(Point2D rootPoint) {
        return search(root, rootPoint);
    }

    private Optional<FreeItem> search(PlacedView container, Point2D rootPoint) {
        boolean free = container.model() instanceof ZoneContent content && content.isFree();
        for (int i : topFirst(container, free)) {
            Optional<PlacedView> child = container.child(i);
            if (child.isEmpty()) {
                continue;
            }
            PlacedView c = child.get();
            Optional<Point2D> local = c.toLocal(rootPoint);
            if (local.isEmpty() || !c.containsLocal(local.get())) {
                continue;
            }
            // Items of free zones are only found in texts and zones.
            if (canHoldFreeZones(c.model())) {
                Optional<FreeItem> inner = search(c, rootPoint);
                if (inner.isPresent()) {
                    return inner;
                }
            }
            if (free) {
                // The outline of the item itself: turned, for a turned zone.
                Shape outline = c.toRootTransform().createTransformedShape(new Rectangle2D.Double(0, 0,
                        c.view().getInternalWidth(), c.view().getInternalHeight()));
                return Optional.of(new FreeItem(MDCPosition.of(c.path()), c.model() instanceof Picture, outline,
                        container.toRootTransform(),
                        container.view().getDirection() == TextDirection.RIGHT_TO_LEFT));
            }
        }
        return Optional.empty();
    }

    private static boolean canHoldFreeZones(ModelElement model) {
        return model instanceof HieroglyphicText || model instanceof Zone || model instanceof ZoneContent;
    }

    /// The indices of the children, the one drawn on top first. Also used by
    /// [PositionLocator], for clicks in a free zone.
    ///
    /// @param free is `container` a free zone (its pictures are then drawn
    ///        below its zones)?
    static List<Integer> topFirst(PlacedView container, boolean free) {
        List<Integer> pictures = new ArrayList<>();
        List<Integer> others = new ArrayList<>();
        for (int i = container.childCount() - 1; i >= 0; i--) {
            if (free && container.subView(i).getModel() instanceof Picture) {
                pictures.add(i);
            } else {
                others.add(i);
            }
        }
        others.addAll(pictures);
        return others;
    }
}
