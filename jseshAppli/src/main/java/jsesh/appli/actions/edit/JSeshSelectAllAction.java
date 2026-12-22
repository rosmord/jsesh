package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.AbstractViewAction;
import jhd.applicationframework.app.action.edit.SelectAllAction;
import jhd.applicationframework.util.ResourceBundleUtil;

import jsesh.appli.documentview.JSeshView;

@SuppressWarnings("serial")
public class JSeshSelectAllAction extends AbstractViewAction<JSeshView> {

	public JSeshSelectAllAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		ResourceBundleUtil labels = ResourceBundleUtil
				.getBundle("jhd.applicationframework.app.Labels");
		labels.configureAction(this, SelectAllAction.ID);
	}

	public void actionPerformed(ActionEvent e) {
		JSeshView v= (JSeshView) getActiveView();
		if (v != null) {
			v.getEditor().getWorkflow().moves().selectAll();
		}
	}

}
