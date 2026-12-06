/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.appli.actions.BundleHelper;
import jsesh.document.caret.MDCCaret;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.model.MDCPosition;
import jsesh.utils.datatypes.LineNumberHelper;

/**
 * This action inserts a computed line number.
 * <p>
 * The line number is computed in the following way:
 * <ul>
 * <li>if there is no existing line number, line number |1- is inserted.
 * <li>if there is a line number indication X <em>before</em> the current
 * position,
 * the next line number is computed, by incremented the last number which
 * appears
 * in X. For instance, if X is <code>|col 12, l. 13-</code>, the inserted
 * line number will be <code>|col 12, l. 14-</code>.
 * </ul>
 * 
 * @author rosmord
 */
public class InsertNextLineNumberAction extends AbstractCoreViewAction {

	public static final String ID = "edit.insertNextLineNumber";

	public InsertNextLineNumberAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this,ID);
	}

	public void actionPerformed(ActionEvent e) {
		viewCore().ifPresent(v -> {
			// Use the position where the number will be inserted, which may be in a zone.
			MDCCaret caret = v.getCaret();
			MDCPosition insertion = caret.getScope().positionAt(caret.getLocalInsertPosition().getIndex());
			String textPos = v.getOriginalDocumentCoordinates(insertion);
			String nextLine = "".equals(textPos) ? "1"
					: LineNumberHelper.incrementLineNumber(textPos);
			v.insertLineNumber(nextLine);
		});
	}

}
