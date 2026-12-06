package jsesh.render.draw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import jsesh.model.MDCPosition;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.render.view.MDCView;
import jsesh.ui.editor.JMDCEditor;

/// The cursor geometry is computed from the views only: no `Graphics2D` needed.
class CursorLocatorTest {

    private static final double EPSILON = 1e-6;

    private final JMDCEditor editor = new JMDCEditor();

    private Optional<CursorShape> locate(String mdc, MDCPosition position) {
        editor.setMDCText(mdc);
        return new TextGeometry(editor.getView(), editor.getJSeshStyle()).cursorAt(position);
    }

    private static Rectangle2D bounds(MDCView v, MDCView parent) {
        return new Rectangle2D.Double(v.getPosition().x, v.getPosition().y, v.getWidth(), v.getHeight());
    }

    @Test
    void topLevelCursorStandsBetweenTwoViews() {
        Optional<CursorShape> location = locate("A1-N5-D21", new MDCPosition(1));
        assertTrue(location.isPresent());
        assertTrue(location.get().wide());
        MDCView root = editor.getView();
        Rectangle2D first = bounds(root.getSubView(0), root);
        Rectangle2D second = bounds(root.getSubView(1), root);
        // A single line, in the gap between the two views.
        assertEquals(1, location.get().lines().size());
        double x = location.get().lines().get(0).getX1();
        assertTrue(x >= first.getMaxX() - EPSILON && x <= second.getMinX() + EPSILON);
    }

    @Test
    void columnCursorBetweenTwoViewsIsASingleLineInTheGap() {
        editor.setTextOrientation(TextOrientation.VERTICAL);
        Optional<CursorShape> location = locate("A1-N5-D21", new MDCPosition(1));
        assertTrue(location.isPresent());
        assertEquals(1, location.get().lines().size());
        MDCView root = editor.getView();
        MDCView first = root.getSubView(0);
        MDCView second = root.getSubView(1);
        Line2D line = location.get().lines().get(0);
        // Horizontal line, in the gap between the two quadrats.
        assertEquals(line.getY1(), line.getY2(), EPSILON);
        assertTrue(line.getY1() >= first.getPosition().y + first.getHeight() - EPSILON);
        assertTrue(line.getY1() <= second.getPosition().y + EPSILON);
    }

    @Test
    void cursorAtStartAndEndOfText() {
        Optional<CursorShape> start = locate("A1-N5", new MDCPosition(0));
        assertTrue(start.isPresent());
        assertEquals(1, start.get().lines().size());
        assertEquals(editor.getView().getSubView(0).getPosition().x, start.get().lines().get(0).getX1(), EPSILON);

        Optional<CursorShape> end = locate("A1-N5", new MDCPosition(2));
        assertTrue(end.isPresent());
        MDCView last = editor.getView().getSubView(1);
        assertEquals(last.getPosition().x + last.getWidth(), end.get().lines().get(0).getX1(), EPSILON);
    }

    @Test
    void cursorIgnoresMarginNote() {
        // Views: 0 A1, 1 margin note, 2 N5.
        Line2D before = locate("A1-%inmargin(D21)-N5", new MDCPosition(1)).orElseThrow().lines().get(0);
        Line2D after = locate("A1-%inmargin(D21)-N5", new MDCPosition(2)).orElseThrow().lines().get(0);
        assertEquals(before.getX1(), after.getX1(), EPSILON);
        assertEquals(before.getY1(), after.getY1(), EPSILON);
    }

    @Test
    void clickInAMarginNoteEntersIt() {
        editor.setMDCText("A1-%inmargin(D21)-N5");
        MDCView marginNote = editor.getView().getSubView(1);
        MDCPosition position = new TextGeometry(editor.getView(), editor.getJSeshStyle()).positionAt(
                new java.awt.geom.Point2D.Double(marginNote.getPosition().x + marginNote.getWidth() / 4,
                        marginNote.getPosition().y + marginNote.getHeight() / 2));
        assertEquals(3, position.getPath().length);
        assertEquals(1, position.getPath()[0]);
    }

    @Test
    void cursorInEmptyText() {
        Optional<CursorShape> location = locate("", new MDCPosition(0));
        assertTrue(location.isPresent());
        Line2D line = location.get().lines().get(0);
        assertEquals(0, line.getX1(), EPSILON);
        assertEquals(0, line.getY1(), EPSILON);
    }

    @Test
    void noCursorAfterLineBreak() {
        // Position 2 stands after the break: the cursor is at the start of the next line, not after the break.
        Optional<CursorShape> location = locate("A1-!-N5", new MDCPosition(2));
        assertTrue(location.isPresent());
        MDCView after = editor.getView().getSubView(2);
        assertEquals(1, location.get().lines().size());
        assertEquals(after.getPosition().x, location.get().lines().get(0).getX1(), EPSILON);
        assertEquals(after.getPosition().y, location.get().lines().get(0).getY1(), EPSILON);
    }

    @Test
    void innerCursorStandsBetweenTheSubviewsOfItsContainer() {
        // Quadrat 1 is "N5*N5*N5": a row of three signs inside a horizontal box.
        Optional<CursorShape> location = locate("A1-N5*N5*N5-D21:D21", MDCPosition.of(1, 0, 1));
        assertTrue(location.isPresent());
        assertFalse(location.get().wide());
        assertEquals(1, location.get().lines().size());

        MDCView quadrat = editor.getView().getSubView(1);
        MDCView hbox = quadrat.getSubView(0);
        Line2D line = location.get().lines().get(0);
        // Vertical line.
        assertEquals(line.getX1(), line.getX2(), EPSILON);
        // The line is expressed in the root's coordinates: offset the container's subviews.
        double offset = quadrat.getPosition().x + hbox.getPosition().x;
        double leftOfGap = offset + hbox.getSubView(0).getPosition().x + hbox.getSubView(0).getWidth();
        double rightOfGap = offset + hbox.getSubView(1).getPosition().x;
        assertTrue(line.getX1() >= leftOfGap - EPSILON && line.getX1() <= rightOfGap + EPSILON);
        // And it is inside the quadrat.
        Rectangle2D quadratBounds = new Rectangle2D.Double(quadrat.getPosition().x, quadrat.getPosition().y,
                quadrat.getWidth(), quadrat.getHeight());
        assertTrue(quadratBounds.contains(line.getX1(), (line.getY1() + line.getY2()) / 2));

        // Moving the gap moves the line.
        Optional<CursorShape> next = new TextGeometry(editor.getView(), editor.getJSeshStyle())
                .cursorAt(MDCPosition.of(1, 0, 2));
        assertTrue(next.get().lines().get(0).getX1() > line.getX1());
    }

    @Test
    void innerCursorBetweenRowsIsHorizontal() {
        Optional<CursorShape> location = locate("A1-N5*N5*N5-D21:D21", MDCPosition.of(2, 1));
        assertTrue(location.isPresent());
        Line2D line = location.get().lines().get(0);
        assertEquals(line.getY1(), line.getY2(), EPSILON);
    }

    @Test
    void positionsOutsideOfTheViewGiveNothing() {
        assertTrue(locate("A1-N5", new MDCPosition(3)).isEmpty());
        assertTrue(locate("A1-N5", MDCPosition.of(5, 0, 1)).isEmpty());
        // A1 is a single sign: no gap inside it.
        assertTrue(locate("A1-N5", MDCPosition.of(0, 0, 0, 1)).isEmpty());
    }

    @Test
    void cursorInAbsoluteGroupMarksTheEndOfThePrecedingSign() {
        // An absolute group: signs are placed explicitly, the cursor stands in their order.
        String mdc = "A1-n**x{{967,79,100}}**N5{{0,0,100}}-D21";
        Optional<CursorShape> location = locate(mdc, MDCPosition.of(1, 0, 0, 1));
        assertTrue(location.isPresent());
        assertFalse(location.get().wide());
        assertEquals(1, location.get().lines().size());
        Line2D line = location.get().lines().get(0);
        assertEquals(line.getX1(), line.getX2(), EPSILON);

        MDCView quadrat = editor.getView().getSubView(1);
        MDCView group = quadrat.getSubView(0).getSubView(0);
        MDCView sign = group.getSubView(0);
        double offset = quadrat.getPosition().x + quadrat.getSubView(0).getPosition().x + group.getPosition().x;
        assertEquals(offset + sign.getPosition().x + sign.getWidth(), line.getX1(), EPSILON);

        // The next gap marks another sign.
        Optional<CursorShape> next = locate(mdc, MDCPosition.of(1, 0, 0, 2));
        assertTrue(next.isPresent());
        assertTrue(Math.abs(next.get().lines().get(0).getX1() - line.getX1()) > EPSILON);
    }

    @Test
    void cursorInLigatureFollowsThePlacementOfTheSigns() {
        // In the ligature table, the two signs of i&i are side by side.
        Optional<CursorShape> location = locate("A1-i&i-D21", MDCPosition.of(1, 0, 0, 1));
        assertTrue(location.isPresent());
        assertFalse(location.get().wide());
        Line2D line = location.get().lines().get(0);
        // Vertical line, between the two signs.
        assertEquals(line.getX1(), line.getX2(), EPSILON);
        MDCView quadrat = editor.getView().getSubView(1);
        MDCView hbox = quadrat.getSubView(0);
        MDCView ligature = hbox.getSubView(0);
        double offset = quadrat.getPosition().x + hbox.getPosition().x + ligature.getPosition().x;
        MDCView first = ligature.getSubView(0);
        MDCView second = ligature.getSubView(1);
        assertTrue(line.getX1() >= offset + first.getPosition().x + first.getWidth() - EPSILON);
        assertTrue(line.getX1() <= offset + second.getPosition().x + EPSILON);
    }

    // ---- Edges of rows and quadrats: inside positions, distinct from the outer gaps ----

    private Line2D thinLine(String mdc, MDCPosition position) {
        Optional<CursorShape> location = locate(mdc, position);
        assertTrue(location.isPresent(), position.toString());
        assertFalse(location.get().wide(), position.toString());
        assertEquals(1, location.get().lines().size());
        return location.get().lines().get(0);
    }

    @Test
    void cursorAtTheEndsOfARowIsAVerticalLineAtTheEdgeOfItsSigns() {
        String mdc = "A1-N5*N5*N5-D21:D21";
        editor.setMDCText(mdc);
        MDCView quadrat = editor.getView().getSubView(1);
        MDCView hbox = quadrat.getSubView(0);
        double offset = quadrat.getPosition().x + hbox.getPosition().x;
        MDCView first = hbox.getSubView(0);
        MDCView last = hbox.getSubView(2);

        Line2D start = thinLine(mdc, MDCPosition.of(1, 0, 0));
        assertEquals(start.getX1(), start.getX2(), EPSILON);
        assertEquals(offset + first.getPosition().x, start.getX1(), EPSILON);

        Line2D end = thinLine(mdc, MDCPosition.of(1, 0, 3));
        assertEquals(end.getX1(), end.getX2(), EPSILON);
        assertEquals(offset + last.getPosition().x + last.getWidth(), end.getX1(), EPSILON);

        // And it is not the cursor outside the quadrat.
        Optional<CursorShape> outside = locate(mdc, new MDCPosition(2));
        assertTrue(outside.get().wide());
        assertTrue(end.getX1() < outside.get().lines().get(0).getX1() + EPSILON);
    }

    @Test
    void cursorAtTheTopAndBottomOfAQuadratIsAHorizontalLine() {
        String mdc = "A1-N5*N5*N5-D21:D21";
        editor.setMDCText(mdc);
        MDCView quadrat = editor.getView().getSubView(2);
        MDCView firstRow = quadrat.getSubView(0);
        MDCView lastRow = quadrat.getSubView(1);

        Line2D top = thinLine(mdc, MDCPosition.of(2, 0));
        assertEquals(top.getY1(), top.getY2(), EPSILON);
        assertEquals(quadrat.getPosition().y + firstRow.getPosition().y, top.getY1(), EPSILON);

        Line2D between = thinLine(mdc, MDCPosition.of(2, 1));
        assertEquals(between.getY1(), between.getY2(), EPSILON);

        Line2D bottom = thinLine(mdc, MDCPosition.of(2, 2));
        assertEquals(bottom.getY1(), bottom.getY2(), EPSILON);
        assertEquals(quadrat.getPosition().y + lastRow.getPosition().y + lastRow.getHeight(), bottom.getY1(),
                EPSILON);
        assertTrue(top.getY1() < between.getY1() && between.getY1() < bottom.getY1());
    }

    @Test
    void edgeCursorsOfAOneSignQuadratAreAllDifferent() {
        String mdc = "A1-N5-D21";
        Line2D top = thinLine(mdc, MDCPosition.of(1, 0));
        Line2D left = thinLine(mdc, MDCPosition.of(1, 0, 0));
        Line2D right = thinLine(mdc, MDCPosition.of(1, 0, 1));
        Line2D bottom = thinLine(mdc, MDCPosition.of(1, 1));
        assertEquals(top.getY1(), top.getY2(), EPSILON);
        assertEquals(bottom.getY1(), bottom.getY2(), EPSILON);
        assertEquals(left.getX1(), left.getX2(), EPSILON);
        assertEquals(right.getX1(), right.getX2(), EPSILON);
        assertTrue(left.getX1() < right.getX1());
        assertTrue(top.getY1() < bottom.getY1());
    }

    @Test
    void startOfARowIsOnTheRightInRightToLeftText() {
        editor.setTextDirection(TextDirection.RIGHT_TO_LEFT);
        String mdc = "A1-N5*N5*N5-D21";
        Line2D start = thinLine(mdc, MDCPosition.of(1, 0, 0));
        Line2D end = thinLine(mdc, MDCPosition.of(1, 0, 3));
        assertTrue(start.getX1() > end.getX1());
    }

    @Test
    void edgesOfLigaturesStillHaveNoCursorOfTheirOwn() {
        assertTrue(locate("A1-i&i-D21", MDCPosition.of(1, 0, 0, 0)).isEmpty());
        assertTrue(locate("A1-i&i-D21", MDCPosition.of(1, 0, 0, 2)).isEmpty());
    }

    @Test
    void cursorBeforeLatinTextInRightToLeftZoneIsNotInTheMiddleOfTheText() {
        // The start of the latin run is at its left side, away from G17.
        Optional<CursorShape> location = locate("%zone[dir=rl](A1-G17-+lle texte avance bien+s-B1-C1)-|1-!",
                MDCPosition.of(0, 0, 2));
        assertTrue(location.isPresent());
        MDCView zoneContent = editor.getView().getSubView(0).getSubView(0);
        java.util.List<Line2D> lines = location.get().lines();
        // One line at the side of G17 (view 1) facing the text, and one at the start (left side)
        // of the first latin character (view 2). No line in the middle of the text.
        assertEquals(2, lines.size());
        double offset = lines.get(0).getX1() - zoneContent.getSubViewBounds(1).getMinX();
        assertEquals(zoneContent.getSubViewBounds(2).getMinX() + offset, lines.get(1).getX1(), EPSILON);
    }
}
