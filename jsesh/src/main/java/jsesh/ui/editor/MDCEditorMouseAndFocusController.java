/*
Copyright Serge Rosmorduc
contributor(s) : Serge J. P. Thomas for the fonts
serge.rosmorduc@qenherkhopeshef.org

This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

This software is governed by the CeCILL license under French law and
abiding by the rules of distribution of free software.  You can  use, 
modify and/ or redistribute the software under the terms of the CeCILL
license as circulated by CEA, CNRS and INRIA at the following URL
"http://www.cecill.info". 

As a counterpart to the access to the source code and  rights to copy,
modify and redistribute granted by the license, users are provided only
with a limited warranty  and the software's author,  the holder of the
economic rights,  and the successive licensors  have only  limited
liability. 

In this respect, the user's attention is drawn to the risks associated
with loading,  using,  modifying and/or developing or reproducing the
software by the user in light of its specific status of free software,
that may mean  that it is complicated to manipulate,  and  that  also
therefore means  that it is reserved for developers  and  experienced
professionals having in-depth computer knowledge. Users are therefore
encouraged to load and test the software's suitability as regards their
requirements in conditions enabling the security of their systems and/or 
data to be ensured and,  more generally, to use and operate it in the 
same conditions as regards security. 

The fact that you are presently reading this means that you have had
knowledge of the CeCILL license and that you accept its terms.
 */
/*
 * Created on 1 nov. 2004
 */
package jsesh.ui.editor;

import java.awt.Point;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

import javax.swing.SwingUtilities;
import javax.swing.event.MouseInputAdapter;

import jsesh.render.draw.FreeItemLocator.FreeItem;

/**
 * Manages events that occur in a JMDCEditor. Keyboard events are managed by a
 * MDCEditorKeyManager. Was originally an inner class; moved to its own file to
 * increase readability.
 * 
 * @author S. Rosmorduc
 *  
 */

final class MDCEditorMouseAndFocusController extends MouseInputAdapter implements
		FocusListener {
	private JMDCEditor editor;

	private boolean dragging;

	/// How far (in pixels) the mouse must move before an item of a free zone
	/// starts moving: a simple click on a picture only places the cursor.
	private static final int MOVE_THRESHOLD = 3;

	/// The item of a free zone the mouse may move: the picture pressed on, or
	/// any item pressed on with Alt (Option) or in free move mode. Null otherwise.
	private FreeItem freeItem;

	/// Where the mouse was pressed on [#freeItem], in pixels.
	private Point pressPoint;

	/// Is [#freeItem] being moved (the mouse went past the threshold)?
	private boolean moving;

	/// Was the move cancelled with Escape? The rest of the drag is then
	/// ignored.
	private boolean moveCancelled;

	MDCEditorMouseAndFocusController() {		
	}

	public void attachTo(JMDCEditor editor) {
		this.editor = editor;
		editor.addMouseListener(this);
		editor.addMouseMotionListener(this);
		editor.addFocusListener(this);
		editor.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ESCAPE && moving) {
					cancelMove();
					e.consume();
				}
			}
		});
	}

	private void cancelMove() {
		moving = false;
		moveCancelled = true;
		freeItem = null;
		editor.setFreeMoveOutline(null);
	}

	
	/// A double-click on a picture activates it; a triple click selects the
	/// line.
	public void mouseClicked(MouseEvent e) {
		if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1 && !e.isShiftDown()
				&& !e.isPopupTrigger()) {
			this.editor.activatePictureAt(e.getPoint());
		}
		if (e.getClickCount() == 3 && e.getButton() == MouseEvent.BUTTON1) {
			this.editor.moveCursorToMouse(e.getPoint());
			this.getWorkflow().moves().selectCurrentLine();
			editor.requestFocusInWindow();
		}
	}


	public void mouseDragged(MouseEvent e) {
		if (moveCancelled) {
			return;
		}
		// With a context menu, only the left button selects (or moves) by dragging.
		if (hasContextMenu() && !SwingUtilities.isLeftMouseButton(e)) {
			return;
		}
		if (freeItem != null) {
			dragFreeItem(e.getPoint());
			return;
		}
		if (editor.isFreeMoveMode()) {
			// In move mode, dragging never selects text.
			return;
		}
		if (!dragging) {
			editor.getWorkflow().moves().setMarkToCursor();
		}
		Point p =  e.getPoint();
		this.editor.moveCursorToMouse(p);
		editor.requestFocusInWindow();
		dragging = true;
	}

	/// A click moves the cursor; Shift-click extends the selection.
	///
	/// The right button (or Ctrl-click on a Mac) opens the context menu, if
	/// the editor has one ([JMDCEditor#setContextMenuProvider]); otherwise it
	/// extends the selection, as in older versions. The popup trigger is the
	/// press on macOS and Linux, and the release on Windows: both are tested.
	public void mousePressed(MouseEvent e) {
		int action = 0;
		// A selection made by dragging ends when the mouse is released (the
		// next press used to be ignored instead).
		dragging = false;
		if (hasContextMenu()) {
			if (e.isPopupTrigger()) {
				editor.showContextMenu(e.getPoint());
				return;
			}
			if (!SwingUtilities.isLeftMouseButton(e)) {
				// The menu may come at the release (Windows).
				return;
			}
		}
		if (e.getButton() == MouseEvent.BUTTON1) {
			action = 1;
			if ((e.isShiftDown()))
				action = 2;
		} else if (e.getButton() == MouseEvent.BUTTON3) {
			action = 2;
		}
		if (action == 1) {
			Point p =  e.getPoint();
			this.editor.moveCursorToMouse(p);
			getWorkflow().moves().clearSelection();
			editor.requestFocusInWindow();
			// A picture of a free zone (or, with Alt or in move mode, any of its items) may be moved.
			freeItem = editor.freeItemAt(p)
					.filter(item -> item.picture() || e.isAltDown() || editor.isFreeMoveMode()).orElse(null);
			pressPoint = p;
			moving = false;
			moveCancelled = false;
		} else if (action == 2) {
			Point p =  e.getPoint();
			this.editor.moveMarkToMouse(p);
			editor.requestFocusInWindow();
		}
	}
	
	public void mouseReleased(MouseEvent e) {
		if (hasContextMenu() && e.isPopupTrigger()) {
			// A move in progress, if any, goes on.
			editor.showContextMenu(e.getPoint());
			return;
		}
		if (moving && freeItem != null) {
			dropFreeItem(e.getPoint());
		}
		freeItem = null;
		moving = false;
		moveCancelled = false;
		dragging = false;
	}

	private boolean hasContextMenu() {
		return editor.getContextMenuProvider() != null;
	}

	/// Moves [#freeItem] to the place where the mouse was released.
	private void dropFreeItem(Point p) {
		Point2D delta = freeItem.layoutDelta(editor.toViewPoint(pressPoint), editor.toViewPoint(p));
		double unit = editor.getJSeshStyle().geometry().percentUnit();
		int dx = (int) Math.round(delta.getX() / unit);
		int dy = (int) Math.round(delta.getY() / unit);
		editor.setFreeMoveOutline(null);
		if (dx != 0 || dy != 0) {
			getWorkflow().zones().moveFreeItem(freeItem.position(), dx, dy);
		}
	}

	/// Follows the mouse with the outline of the item being moved. The text
	/// itself only changes when the mouse is released.
	private void dragFreeItem(Point p) {
		if (!moving && p.distance(pressPoint) < MOVE_THRESHOLD) {
			return;
		}
		moving = true;
		Point2D from = editor.toViewPoint(pressPoint);
		Point2D to = editor.toViewPoint(p);
		AffineTransform shift = AffineTransform.getTranslateInstance(to.getX() - from.getX(),
				to.getY() - from.getY());
		editor.setFreeMoveOutline(shift.createTransformedShape(freeItem.outline()));
	}

	public void focusGained(FocusEvent e) {
		getWorkflow().typing().focusGained();
	}

	public void focusLost(FocusEvent e) {
		getWorkflow().typing().focusLost();
	}

	private JMDCEditorWorkflow getWorkflow() {
		return editor.workflow;
	}

}