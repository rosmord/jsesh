package jsesh.appli.actions.text;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.AbstractView;
import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractViewAction;

import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.actionsUtils.EditorAction;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.model.AbsoluteGroup;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.ui.widgets.groupEditor.GroupEditorDialog;

/**
 * The action used to edit a group.
 * 
 * It will open a dialog to edit the group, and then replace the current
 * selection by the edited group.
 * 
 * @author rosmord
 */
@SuppressWarnings("serial")
public class EditGroupAction extends AbstractCoreViewAction {

	public EditGroupAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithIcon(this, appCore().getMdcIconFactory());
	}

	public static final String ID = "text.editGroup";


	public void actionPerformed(java.awt.event.ActionEvent arg0) {
		JSeshView jSeshView = (JSeshView) getActiveView();
		if (jSeshView != null) {
			JMDCEditor editor = jSeshView.getEditor();
			JSeshRenderContext renderContext = editor.getRenderContext();
			JSeshTechRenderContext techContext = JSeshTechRenderContext.buildForComponent(editor);
			AbsoluteGroup g = editor.getWorkflow().groups().buildAbsoluteGroup(renderContext, techContext);

			if (g != null) {
				GroupEditorDialog d = new GroupEditorDialog(renderContext);
				d.setGroup(g);
				int choice = JOptionPane.showConfirmDialog(editor, d, "Group editor", JOptionPane.OK_CANCEL_OPTION,
						JOptionPane.PLAIN_MESSAGE);
				if (choice == JOptionPane.OK_OPTION) {
					editor.getWorkflow().groups().replaceSelectionByAbsoluteGroup(g);
				}
			}
		}
	}

}
