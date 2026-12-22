package jsesh.appli.actions.windows;

import jsesh.appli.documentview.JSeshView;
import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.ActionUtil;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.AbstractCoreApplicationAction;
import jsesh.appli.utils.ComponentMenuActionChecker;

@SuppressWarnings("serial")
public class ToggleGlossaryEditorAction extends AbstractCoreApplicationAction {

	public static final String ID = "windows.toggleGlossaryEditor";

	public ToggleGlossaryEditorAction(Application<JSeshView> app) {
		super(app);
		BundleHelper.getInstance().configureActionWithIcon(this, appCore().getMdcIconFactory());
		// Link this action to the state of the glossary editor.
		appCore().glossaryEditor().addComponentListener(
			new ComponentMenuActionChecker(this));
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		boolean visible = appCore().glossaryEditor().isVisible();
		appCore().glossaryEditor().setVisible(!visible);
		putValue(ActionUtil.SELECTED_KEY, !visible);
	}

}
