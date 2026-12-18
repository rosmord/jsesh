/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.HieroglyphicText;
import jsesh.model.ItemSequence;
import jsesh.model.MDCPosition;
import jsesh.model.MarginNote;
import jsesh.model.MarginNoteParameters;
import jsesh.model.Picture;
import jsesh.model.PictureParameters;
import jsesh.model.TextBlock;
import jsesh.model.TextScope;
import jsesh.model.TopItem;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.model.ZoneParameters;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;

/// Editing of zones (`%zone(...)`) and margin notes: creating them, changing
/// their settings, moving in and out of them, and moving the items of free
/// zones.
///
/// "Zone" here means the `%zone` blocks of the text. The older commands which
/// shaded or painted "the zone" worked on the selection: they are in
/// [GroupEditing] ([GroupEditing#setShaded(boolean)], [GroupEditing#setRed(boolean)]).
///
/// Obtained from the workflow (`JMDCEditorWorkflow#zones()`).
public final class ZoneEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public ZoneEditing(EditingSession session) {
        this.session = session;
    }

    // ---- creating zones and margin notes ----

    /// Puts the selection in a new zone (`%zone(...)`), with default settings,
    /// or inserts an empty zone if nothing is selected. The cursor is then
    /// placed at the end of the zone's content.
    ///
    /// Zones can't be placed in a cartouche: there, nothing is done.
    ///
    /// @return true if the zone was created.
    public boolean add() {
        return add(ZoneParameters.DEFAULT);
    }

    /// Puts the selection in a new free zone (`%zone[layout=free]`), or
    /// inserts an empty one. See [#add(ZoneParameters)].
    ///
    /// @return true if the zone was created.
    public boolean addFree() {
        return add(ZoneParameters.FREE);
    }

    /// Puts the selection in a new zone with the given settings, or inserts an
    /// empty zone if nothing is selected. The cursor is then placed at the end
    /// of the zone's content.
    ///
    /// Zones can't be placed in a cartouche: there, nothing is done.
    ///
    /// For a free zone, the selected items which can't be placed directly in
    /// it (all but zones and pictures) are put in zones at (0, 0) (see
    /// [ZoneContent#wrapForFreeZone(List)]).
    ///
    /// @param parameters the settings of the new zone.
    /// @return true if the zone was created.
    public boolean add(ZoneParameters parameters) {
        MDCCaret caret = session.getCaret();
        EditingScope scope = session.scope();
        MDCPosition minPos = caret.getLocalMinPosition();
        MDCPosition maxPos = caret.getLocalMaxPosition();
        List<TopItem> content = session.selectedItems();
        if (parameters.free()) {
            content = ZoneContent.wrapForFreeZone(content);
        }
        Zone zone = new Zone(parameters, new ZoneContent(content));
        if (!scope.accepts(List.of(zone))) {
            return false;
        }
        session.getCaret().unsetMark();
        scope.replaceElement(minPos, maxPos, zone);
        placeCaretAtEndOfBlock(scope.toTextPosition(minPos), content.size());
        return true;
    }

    /// Puts the selection in a new margin note, or inserts an empty one if
    /// nothing is selected. The cursor is then placed at the end of its
    /// content.
    ///
    /// Margin notes can't be placed in a cartouche: there, nothing is done.
    ///
    /// @param parameters the settings of the new margin note.
    /// @return true if the margin note was created.
    public boolean addMarginNote(MarginNoteParameters parameters) {
        MDCCaret caret = session.getCaret();
        EditingScope scope = session.scope();
        MDCPosition minPos = caret.getLocalMinPosition();
        MDCPosition maxPos = caret.getLocalMaxPosition();
        List<TopItem> content = session.selectedItems();
        MarginNote marginNote = new MarginNote(parameters, new ZoneContent(content));
        if (!scope.accepts(List.of(marginNote))) {
            return false;
        }
        session.getCaret().unsetMark();
        scope.replaceElement(minPos, maxPos, marginNote);
        placeCaretAtEndOfBlock(scope.toTextPosition(minPos), content.size());
        return true;
    }

    /// Puts the cursor inside a block (zone or margin note), whose only child
    /// is its content, after the content's last item.
    ///
    /// @param block the position of the block in the text.
    /// @param size the number of items of its content.
    private void placeCaretAtEndOfBlock(MDCPosition block, int size) {
        int[] blockPath = block.getPath();
        int[] path = Arrays.copyOf(blockPath, blockPath.length + 2);
        path[blockPath.length] = 0;
        path[blockPath.length + 1] = size;
        session.getCaret().setInsertPosition(MDCPosition.of(path));
    }

    // ---- the zone around the cursor ----

    /// The innermost zone around the cursor.
    ///
    /// @return the zone, or empty if the cursor is not in a zone.
    public Optional<Zone> getCurrent() {
        List<Zone> zones = enclosingZones();
        return zones.isEmpty() ? Optional.empty() : Optional.of(zones.get(0));
    }

    /// The settings of the innermost zone around the cursor.
    ///
    /// @return the settings, or empty if the cursor is not in a zone.
    public Optional<ZoneParameters> getParametersAtCaret() {
        return getCurrent().map(Zone::getParameters);
    }

    /// Changes the settings of the innermost zone around the cursor. The change
    /// can be undone, and the cursor stays where it was.
    ///
    /// @param parameters the new settings.
    /// @return false if the cursor is not in a zone.
    public boolean setParametersAtCaret(ZoneParameters parameters) {
        if (enclosingZones().isEmpty()) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        MDCPosition cursor = caret.getInsertExactPosition();
        HieroglyphicText text = caret.getModel();
        TextScope contentScope = innermostZoneContentScope();
        // The zone's content is [... zoneIndex, 0]: the zone sits in the scope above.
        int[] contentPath = contentScope.getPath();
        int zoneIndex = contentPath[contentPath.length - 2];
        TextScope zoneScope = TextScope.of(Arrays.copyOf(contentPath, contentPath.length - 2));
        ZoneContent oldContent = (ZoneContent) contentScope.resolve(text);
        List<TopItem> items = oldContent.getItemsBetween(0, oldContent.getNumberOfChildren());
        // A zone which becomes free: its other items are put in a zone.
        boolean wrapped = parameters.free() && !items.stream().allMatch(ZoneContent::acceptedInFreeZone);
        if (parameters.free()) {
            items = ZoneContent.wrapForFreeZone(items);
        }
        Zone newZone = new Zone(parameters, new ZoneContent(items));
        EditingScope scope = new EditingScope(session.getModel(), zoneScope);
        session.getCaret().unsetMark();
        scope.replaceElement(new MDCPosition(zoneIndex), new MDCPosition(zoneIndex + 1), newZone);
        if (wrapped) {
            // The structure changed: the cursor goes to the end of the zone.
            int[] path = Arrays.copyOf(contentPath, contentPath.length + 1);
            path[contentPath.length] = items.size();
            caret.setInsertPosition(MDCPosition.of(path));
        } else {
            // The structure is unchanged: the cursor is still valid.
            caret.setInsertPosition(cursor);
        }
        return true;
    }

    /// Starts trying settings on the innermost zone around the cursor, as for
    /// the "Apply" button of a dialog. The text must not be edited by other
    /// means while the preview is in use.
    ///
    /// @return the preview, or empty if the cursor is not in a zone.
    public Optional<ZoneParametersPreview> previewParametersAtCaret() {
        return enclosingZones().isEmpty() ? Optional.empty()
                : Optional.of(new ZoneParametersPreview(this, session));
    }

    /// Is the innermost zone around the cursor placed in a free zone (where it
    /// has a position, `x` and `y`)?
    ///
    /// @return true if the cursor is in a zone whose parent is a free zone.
    public boolean isCurrentZoneInFreeZone() {
        return getCurrent().map(zone -> zone.getParent() instanceof ZoneContent c && c.isFree()).orElse(false);
    }

    /// Removes the innermost zone around the cursor, and puts its content in
    /// the zone's place, in the zone's parent: the reverse of [#add()]. The
    /// change can be undone, and the cursor stays at the same place in the
    /// content.
    ///
    /// @return false if the cursor is not in a zone.
    public boolean unwrap() {
        if (enclosingZones().isEmpty()) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        int[] cursorPath = caret.getInsertExactPosition().getPath();
        HieroglyphicText text = caret.getModel();
        TextScope contentScope = innermostZoneContentScope();
        // The zone's content is [... zoneIndex, 0]: the zone sits in the scope above.
        int[] contentPath = contentScope.getPath();
        int zoneIndex = contentPath[contentPath.length - 2];
        TextScope zoneScope = TextScope.of(Arrays.copyOf(contentPath, contentPath.length - 2));
        ZoneContent content = (ZoneContent) contentScope.resolve(text);
        List<TopItem> items = content.getItemsBetween(0, content.getNumberOfChildren());
        EditingScope scope = new EditingScope(session.getModel(), zoneScope);
        if (!scope.accepts(items)) {
            return false;
        }
        session.getCaret().unsetMark();
        scope.replaceElement(new MDCPosition(zoneIndex), new MDCPosition(zoneIndex + 1), items);
        // [... zoneIndex, 0, k, rest] becomes [... zoneIndex + k, rest].
        int[] path = new int[cursorPath.length - 2];
        System.arraycopy(cursorPath, 0, path, 0, zoneScope.depth());
        path[zoneScope.depth()] = zoneIndex + cursorPath[contentPath.length];
        System.arraycopy(cursorPath, contentPath.length + 1, path, zoneScope.depth() + 1,
                cursorPath.length - contentPath.length - 1);
        caret.setInsertPosition(MDCPosition.of(path));
        return true;
    }

    /// Selects the whole content of the innermost zone around the cursor.
    ///
    /// @return false if the cursor is not in a zone.
    public boolean selectCurrent() {
        if (enclosingZones().isEmpty()) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        TextScope contentScope = innermostZoneContentScope();
        int size = contentScope.resolve(caret.getModel()).getNumberOfChildren();
        caret.setInsertPosition(contentScope.positionAt(0));
        caret.setMarkPosition(contentScope.positionAt(size));
        return true;
    }

    /// Moves the cursor out of the innermost zone around it, to the place just
    /// before this zone: the parent zone (if any) becomes the current one. Any
    /// selection is cleared.
    ///
    /// @return false if the cursor is not in a zone.
    public boolean moveToParent() {
        if (enclosingZones().isEmpty()) {
            return false;
        }
        // The zone's content is [... zoneIndex, 0]: the zone sits in the scope above.
        int[] contentPath = innermostZoneContentScope().getPath();
        int zoneIndex = contentPath[contentPath.length - 2];
        TextScope zoneScope = TextScope.of(Arrays.copyOf(contentPath, contentPath.length - 2));
        session.getCaret().unsetMark();
        session.getCaret().setInsertPosition(zoneScope.positionAt(zoneIndex));
        session.followCaret();
        return true;
    }

    /// The text orientation in force at the insertion point: the one of the
    /// innermost enclosing zone which sets one, or `fallback`.
    ///
    /// @param fallback the orientation of the text outside any zone setting it.
    public TextOrientation getTextOrientationAtCaret(TextOrientation fallback) {
        for (Zone zone : enclosingZones()) {
            if (zone.getParameters().orientation() != null) {
                return zone.getParameters().orientation();
            }
        }
        return fallback;
    }

    /// The text direction in force at the insertion point: the one of the
    /// innermost enclosing zone which sets one, or `fallback`.
    ///
    /// @param fallback the direction of the text outside any zone setting it.
    public TextDirection getTextDirectionAtCaret(TextDirection fallback) {
        for (Zone zone : enclosingZones()) {
            if (zone.getParameters().direction() != null) {
                return zone.getParameters().direction();
            }
        }
        return fallback;
    }

    // ---- margin notes ----

    /// The settings of the margin note around the cursor, if the innermost
    /// block (zone or margin note) around the cursor is a margin note.
    ///
    /// @return the settings, or empty if the cursor is not in a margin note.
    public Optional<MarginNoteParameters> getMarginNoteParametersAtCaret() {
        HieroglyphicText text = session.getCaret().getModel();
        return innermostMarginNoteContentScope()
                .map(scope -> ((MarginNote) ((ZoneContent) scope.resolve(text)).getParent())
                        .getMarginNoteParameters());
    }

    /// Changes the settings of the margin note around the cursor (see
    /// [#getMarginNoteParametersAtCaret()]). The change can be undone, and the
    /// cursor stays where it was.
    ///
    /// @param parameters the new settings.
    /// @return false if the cursor is not in a margin note.
    public boolean setMarginNoteParametersAtCaret(MarginNoteParameters parameters) {
        Optional<TextScope> found = innermostMarginNoteContentScope();
        if (found.isEmpty()) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        MDCPosition cursor = caret.getInsertExactPosition();
        HieroglyphicText text = caret.getModel();
        TextScope contentScope = found.get();
        // The note's content is [... noteIndex, 0]: the note sits in the scope above.
        int[] contentPath = contentScope.getPath();
        int noteIndex = contentPath[contentPath.length - 2];
        TextScope noteScope = TextScope.of(Arrays.copyOf(contentPath, contentPath.length - 2));
        ZoneContent oldContent = (ZoneContent) contentScope.resolve(text);
        MarginNote newNote = new MarginNote(parameters,
                new ZoneContent(oldContent.getItemsBetween(0, oldContent.getNumberOfChildren())));
        EditingScope scope = new EditingScope(session.getModel(), noteScope);
        session.getCaret().unsetMark();
        scope.replaceElement(new MDCPosition(noteIndex), new MDCPosition(noteIndex + 1), newNote);
        // The structure is unchanged: the cursor is still valid.
        caret.setInsertPosition(cursor);
        return true;
    }

    // ---- free zones ----

    /// Is the cursor directly in a free zone (between its items, not inside
    /// one of its zones)? Items inserted there are placed at a position.
    public boolean isCaretInFreeZone() {
        MDCCaret caret = session.getCaret();
        return caret.getScope().resolve(caret.getModel()) instanceof ZoneContent c && c.isFree();
    }

    /// Moves an item of a free zone (a zone or a picture): its `x` and `y`
    /// change by the given amounts, and stay ≥ 0. The change can be undone in
    /// one step; the cursor and the selection stay where they were (the
    /// structure of the text doesn't change).
    ///
    /// @param item the position of the item in the text (the path of child
    ///             indices leading to it).
    /// @param dx   the change of `x`, in percent of a quadrat (positive towards
    ///             the end edge of the free zone: the right edge, or the left
    ///             one in right-to-left text).
    /// @param dy   the change of `y`, in percent of a quadrat (positive
    ///             downwards).
    /// @return false if there is no item of a free zone there.
    public boolean moveFreeItem(MDCPosition item, int dx, int dy) {
        int[] path = item.getPath();
        if (path.length == 0) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        TextScope parentScope = TextScope.of(Arrays.copyOf(path, path.length - 1));
        int index = path[path.length - 1];
        ItemSequence parent;
        try {
            parent = parentScope.resolve(text);
        } catch (RuntimeException e) {
            return false;
        }
        if (!(parent instanceof ZoneContent content) || !content.isFree()
                || index < 0 || index >= parent.getNumberOfChildren()) {
            return false;
        }
        TopItem moved;
        if (parent.getItemAt(index) instanceof Zone zone) {
            ZoneParameters p = zone.getParameters();
            ZoneContent old = zone.getContent();
            moved = new Zone(p.withPosition(Math.max(0, p.xOrZero() + dx), Math.max(0, p.yOrZero() + dy)),
                    new ZoneContent(old.getItemsBetween(0, old.getNumberOfChildren())));
        } else if (parent.getItemAt(index) instanceof Picture picture) {
            PictureParameters p = picture.getParameters();
            moved = picture.withParameters(
                    p.withPosition(Math.max(0, p.xOrZero() + dx), Math.max(0, p.yOrZero() + dy)));
        } else {
            return false;
        }
        MDCPosition cursor = caret.getInsertExactPosition();
        MDCPosition mark = caret.hasMark() ? caret.getMarkPosition() : null;
        EditingScope scope = new EditingScope(session.getModel(), parentScope);
        scope.replaceElement(new MDCPosition(index), new MDCPosition(index + 1), moved);
        caret.setInsertPosition(cursor);
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
        return true;
    }

    // ---- finding the zones around the cursor ----

    /// The zones around the insertion point, innermost first.
    private List<Zone> enclosingZones() {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        List<Zone> zones = new ArrayList<>();
        TextScope textScope = TextScope.containing(text, caret.getInsertExactPosition());
        while (!textScope.isRoot()) {
            if (textScope.resolve(text) instanceof ZoneContent content
                    && content.getParent() instanceof Zone zone) {
                zones.add(zone);
            }
            textScope = textScope.enclosing(text);
        }
        return zones;
    }

    /// The scope of the content of the innermost zone around the insertion
    /// point, which must be in a zone.
    private TextScope innermostZoneContentScope() {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        TextScope contentScope = TextScope.containing(text, caret.getInsertExactPosition());
        while (!(contentScope.resolve(text) instanceof ZoneContent content && content.getParent() instanceof Zone)) {
            contentScope = contentScope.enclosing(text);
        }
        return contentScope;
    }

    /// The scope of the content of the innermost block (zone or margin note)
    /// around the insertion point, if this block is a margin note.
    private Optional<TextScope> innermostMarginNoteContentScope() {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        TextScope textScope = TextScope.containing(text, caret.getInsertExactPosition());
        while (!textScope.isRoot()) {
            if (textScope.resolve(text) instanceof ZoneContent content && content.getParent() instanceof TextBlock) {
                return content.getParent() instanceof MarginNote ? Optional.of(textScope) : Optional.empty();
            }
            textScope = textScope.enclosing(text);
        }
        return Optional.empty();
    }
}
