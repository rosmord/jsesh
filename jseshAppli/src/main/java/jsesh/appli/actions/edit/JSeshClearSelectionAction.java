package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractViewAction;
import jhd.applicationframework.app.action.edit.ClearSelectionAction;
import jhd.applicationframework.util.ResourceBundleUtil;

import jsesh.appli.documentview.JSeshView;

@SuppressWarnings("serial")
/**
 * Clear the selection.
 * <p>Note that we could consider using the notion of abstract selection action, in jhotdraw, or the similar system 
 * used by old versions of JSesh.
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 *
 */
public class JSeshClearSelectionAction extends AbstractViewAction {

	public JSeshClearSelectionAction(Application app, View view) {
		super(app, view);
		ResourceBundleUtil labels = ResourceBundleUtil
				.getBundle("jhd.applicationframework.app.Labels");
		labels.configureAction(this, ClearSelectionAction.ID);
		// The JHotDraw default shortcut (shift-command-A) is used by
		// "edit.toggleInnerCursor" in the editor.
		putValue(ACCELERATOR_KEY, null);
	}

	public void actionPerformed(ActionEvent e) {
		JSeshView v= (JSeshView) getActiveView();
		if (v != null) {
			v.getEditor().getWorkflow().moves().clearSelection();
		}
	}

}
