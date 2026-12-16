package jsesh.ui.editor.actions.group;

import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.actionsUtils.EditingAction;

import java.awt.event.ActionEvent;

/**
 * Center a sign or a group of sign vertically.
 * Add spaces both on top and below those signs.
 */
public class CenterGroupAction extends EditingAction {
    public  static final  String ID = "text.centerGroup";

    public CenterGroupAction(JMDCEditor editor) {
        super(editor);
    }

    @Override
    protected void edit(ActionEvent e) {
        editor.getWorkflow().groups().center();
    }

}
