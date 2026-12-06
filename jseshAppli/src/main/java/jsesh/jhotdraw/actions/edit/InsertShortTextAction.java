package jsesh.jhotdraw.actions.edit;

import java.awt.event.ActionEvent;

import javax.swing.JOptionPane;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.JSeshView;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractViewAction;

@SuppressWarnings("serial")
public class InsertShortTextAction extends AbstractViewAction {

    public static final String ID = "edit.insertShortText";

    public InsertShortTextAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    public void actionPerformed(ActionEvent e) {
        JSeshView v = (JSeshView) getActiveView();
        if (v != null) {
            String s = JOptionPane.showInputDialog(v.getComponent(), "Enter short text");
            if (s != null && !"".equals(s)) {
                String protectedText = s.replaceAll("\\\\", "\\\\");
                protectedText = protectedText.replaceAll("\"", "\\\\\"");
                v.insertMDC("\"" + protectedText + "\"");
            }
        }
    }
}
