/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.layout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import jsesh.model.MarginNote;
import jsesh.model.MarginNoteParameters;
import jsesh.model.MarginNotePosition;
import jsesh.render.view.MDCView;

/// Places the margin notes ([MarginNote]) of the lines or columns of a text.
///
/// Margin notes are not part of the lines: they take no room in them. Each one
/// is anchored on the element which follows it (or on the end of its line),
/// and written before ("start") or after ("end") the line, *across* it. Lines
/// are only moved apart when the configured space is too small.
///
/// In the names used here, *along* is the axis of the lines (x for lines, y
/// for columns), and *across* the other one.
///
/// Limit: margin notes which would overlap are stacked using the positions of
/// their anchors before alignment, justification and tabs.
final class MarginNotePlacer {

    /// A margin note of a line.
    private static final class Entry {
        final MDCView view;
        /// The view it is anchored on, or null for the start of the line.
        MDCView anchor;
        /// Is it anchored after its anchor, rather than at its start?
        boolean afterAnchor;
        /// Its position across the line, relative to the line.
        double across;
        /// Its position along the line, if it has no anchor.
        double lineStart;

        Entry(MDCView view) {
            this.view = view;
        }
    }

    /// The room needed on both sides of a line.
    record Overhang(double before, double after) {
    }

    private final boolean vertical;

    /// The unit of the `sep` option.
    private final double unit;

    /// The margin notes met, but not yet anchored.
    private final List<Entry> pending = new ArrayList<>();

    /// Those of the current line.
    private final List<Entry> line = new ArrayList<>();

    /// Those of the lines already placed.
    private final List<Entry> placed = new ArrayList<>();

    /// The far side of the last line placed (without its margin notes).
    private double lastLineEnd = 0;

    /// The far side of the margin notes already placed after their line.
    private double marginNoteEnd = 0;

    /// @param vertical true for columns, false for lines.
    /// @param unit the unit of the separation of the margin notes.
    MarginNotePlacer(boolean vertical, double unit) {
        this.vertical = vertical;
        this.unit = unit;
    }

    /// A margin note has been met.
    void add(MDCView view) {
        pending.add(new Entry(view));
    }

    boolean hasPending() {
        return !pending.isEmpty();
    }

    /// An element has been added to the current line: the pending margin notes
    /// are anchored at its start.
    void anchor(MDCView view) {
        anchor(view, false);
    }

    /// The text ends: the pending margin notes are anchored after the last
    /// element of the line.
    ///
    /// @param last the last element of the line, or null if it has none.
    void anchorAtEnd(MDCView last) {
        anchor(last, true);
    }

    private void anchor(MDCView view, boolean after) {
        for (Entry e : pending) {
            e.anchor = view;
            e.afterAnchor = after && view != null;
            line.add(e);
        }
        pending.clear();
    }

    /// Places the margin notes of the current line across it. Those which would
    /// overlap are stacked.
    ///
    /// @param start the near side of the line, in its own coordinates.
    /// @param end its far side.
    /// @return the room they need on each side of the line.
    Overhang arrange(double start, double end) {
        double before = 0;
        double after = 0;
        List<Entry> done = new ArrayList<>();
        for (Entry e : line) {
            MarginNoteParameters p = parameters(e.view);
            boolean first = p.position() == MarginNotePosition.START;
            double sep = p.sep() * unit;
            double size = across(e.view);
            double along = along(e, 0);
            double edge = first ? start : end;
            for (Entry other : done) {
                boolean sameSide = parameters(other.view).position() == p.position();
                double otherAlong = along(other, 0);
                if (sameSide && along < otherAlong + length(other.view)
                        && otherAlong < along + length(e.view)) {
                    edge = first ? Math.min(edge, other.across) : Math.max(edge, other.across + across(other.view));
                }
            }
            if (first) {
                e.across = edge - sep - size;
                before = Math.max(before, start - e.across);
            } else {
                e.across = edge + sep;
                after = Math.max(after, e.across + size - end);
            }
            done.add(e);
        }
        return new Overhang(before, after);
    }

    /// Where the current line must start, across the lines.
    ///
    /// @param start where it would start without margin notes.
    /// @param before the room needed before it.
    /// @param pageStart the near side of the page (or of the text).
    /// @return `start`, or more if there is not enough room.
    double lineStart(double start, double before, double pageStart) {
        double result = Math.max(start, marginNoteEnd);
        if (before > 0) {
            result = Math.max(result, Math.max(Math.max(lastLineEnd, marginNoteEnd), pageStart) + before);
        }
        return result;
    }

    /// The current line has been placed.
    ///
    /// @param start its near side, in document coordinates.
    /// @param size its size across.
    /// @param after the room needed after it.
    /// @param offset the translation of the line across.
    /// @param alongOffset the translation of the line along.
    void commit(double start, double size, double after, double offset, double alongOffset) {
        lastLineEnd = start + size;
        if (after > 0) {
            marginNoteEnd = Math.max(marginNoteEnd, lastLineEnd + after);
        }
        for (Entry e : line) {
            e.across += offset;
            e.lineStart = alongOffset;
            placed.add(e);
        }
        line.clear();
    }

    /// Sets the final positions, once the elements of the lines are at their
    /// own.
    ///
    /// @param documentArea the area of the document, to which the margin notes
    ///        are added.
    void finish(Rectangle2D documentArea) {
        for (Entry e : placed) {
            double along = along(e, e.lineStart);
            double x = vertical ? e.across : along;
            double y = vertical ? along : e.across;
            e.view.getPosition().setLocation(x, y);
            documentArea.add(new Rectangle2D.Double(x, y, e.view.getWidth(), e.view.getHeight()));
        }
        placed.clear();
    }

    private double along(Entry e, double defaultValue) {
        MDCView a = e.anchor;
        if (a == null) {
            return defaultValue;
        }
        double result = vertical ? a.getPosition().y - a.getDeltaBaseY() : a.getPosition().x - a.getDeltaBaseX();
        return e.afterAnchor ? result + length(a) : result;
    }

    private double length(MDCView v) {
        return vertical ? v.getHeight() : v.getWidth();
    }

    private double across(MDCView v) {
        return vertical ? v.getWidth() : v.getHeight();
    }

    private static MarginNoteParameters parameters(MDCView view) {
        return ((MarginNote) view.getModel()).getMarginNoteParameters();
    }
}
